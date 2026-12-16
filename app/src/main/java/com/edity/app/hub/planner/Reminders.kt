package com.edity.app.hub.planner

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.edity.app.MainActivity
import com.edity.app.R
import com.edity.app.core.Core
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.core.session.Session
import com.edity.app.core.store.Store
import com.edity.app.design.Palette
import kotlinx.coroutines.cancel
import kotlinx.serialization.Serializable
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** when a reminder rings */
enum class RemindAt(val key: String) {
    Time("atTime"), Hour("hour"), Day("day");

    fun label(timed: Boolean) = when (this) {
        Time -> if (timed) "ตอนถึงเวลา" else "เช้าวันนั้น 09:00"
        Hour -> "ก่อน 1 ชั่วโมง"
        Day -> if (timed) "ก่อน 1 วัน" else "เช้าวันก่อนหน้า 09:00"
    }
}

/** Reminders of planner items, kept and rung by this phone. They belong to an account: nothing rings after signing out */
object Reminders {
    @Serializable
    private data class Kept(val owner: String, val item: String, val at: String, val title: String = "", val body: String = "", val rings: Long = 0)

    private var saved by Store.json<List<Kept>>("reminders")
    private var all by mutableStateOf(saved.orEmpty())
    private val me get() = Session.user?.id.orEmpty()

    fun of(itemId: String): RemindAt? = all.firstOrNull { it.item == itemId && it.owner == me }?.let { k -> RemindAt.entries.firstOrNull { it.key == k.at } }

    /** when an item rings; null when it has no day, is posted, or that moment has passed */
    fun moment(i: PlannerItem, at: RemindAt): ZonedDateTime? {
        val day = i.day ?: return null
        if (i.status == PlannerStatuss.POSTED) return null
        val time = runCatching { LocalTime.parse(i.time?.ifEmpty { null } ?: "09:00") }.getOrNull() ?: return null
        val due = com.edity.app.hub.planner.Day.of(day).atTime(time).atZone(ZoneId.systemDefault())
        val ring = when (at) { RemindAt.Time -> due; RemindAt.Hour -> due.minusHours(1); RemindAt.Day -> due.minusDays(1) }
        return ring.takeIf { it.isAfter(ZonedDateTime.now()) }
    }

    fun set(i: PlannerItem, at: RemindAt?) {
        keep(all.filterNot { it.item == i.id && it.owner == me } + listOfNotNull(at?.let { Kept(me, i.id, it.key) }))
        if (at == null) alarm(i.id, 0) else plan(i)
    }

    /** after every change of the planner: moved items ring on their new day, finished and deleted ones never */
    internal fun sync(items: List<PlannerItem>) {
        val mine = all.filter { it.owner == me }.ifEmpty { return }
        val there = items.associateBy { it.id }
        mine.filter { it.item !in there }.forEach { alarm(it.item, 0) }
        keep(all.filterNot { it.owner == me && it.item !in there })
        mine.forEach { k -> there[k.item]?.let(::plan) }
    }

    private fun plan(i: PlannerItem) {
        val k = all.firstOrNull { it.item == i.id && it.owner == me } ?: return
        val at = RemindAt.entries.first { it.key == k.at }
        val rings = moment(i, at)?.toInstant()?.toEpochMilli() ?: 0
        val next = k.copy(title = i.title, body = listOf(thDate(i.day), i.time.orEmpty(), i.brand).filter { it.isNotBlank() }.joinToString(" "), rings = rings)
        if (next == k) return
        keep(all.map { if (it === k) next else it })
        alarm(i.id, rings)
    }

    /** the phone forgets its alarms when it restarts, and the app's update takes them too */
    internal fun armAll() = all.filter { it.rings > System.currentTimeMillis() }.forEach { alarm(it.item, it.rings) }

    private fun keep(next: List<Kept>) {
        if (next == all) return
        all = next
        saved = next
    }

    /** to the minute, where the person let the app set alarms. Without that the system may ring up to ten minutes late, or an hour when the phone sleeps */
    val exact: Boolean get() = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
    private val alarms get() = Core.context.getSystemService(AlarmManager::class.java)

    /** 0 takes the alarm away */
    private fun alarm(itemId: String, at: Long) {
        fun ring(way: String) = PendingIntent.getBroadcast(Core.context, 0, Intent(Core.context, ReminderReceiver::class.java).setData("edity://$way/$itemId".toUri()), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val soon = ring("reminder")
        val asleep = ring("reminder-asleep")
        alarms.cancel(soon)
        alarms.cancel(asleep)
        if (at == 0L) return
        if (exact) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, soon)
        else {
            // whichever comes first rings, the other finds it done
            alarms.setWindow(AlarmManager.RTC_WAKEUP, at, 10 * 60_000L, soon)
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, asleep)
        }
    }

    @SuppressLint("MissingPermission") // asked for when the reminder was set; without it the system drops the note
    internal fun ring(itemId: String) {
        val k = all.firstOrNull { it.item == itemId && it.owner == me && it.rings > 0 } ?: return
        keep(all.map { if (it === k) k.copy(rings = 0) else it })
        val context = Core.context
        val notes = NotificationManagerCompat.from(context)
        if (!notes.areNotificationsEnabled()) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(Channel, "เตือนจากแพลนเนอร์", NotificationManager.IMPORTANCE_HIGH))
        val open = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW).setData("edity://hub/planner?item=$itemId".toUri())
        notes.notify(
            itemId.hashCode(),
            NotificationCompat.Builder(context, Channel)
                .setSmallIcon(R.drawable.ic_notice).setColor(Palette.SkyDeep.toArgb())
                .setContentTitle(k.title).setContentText(k.body).setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setPriority(NotificationCompat.PRIORITY_HIGH).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(context, itemId.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                .build(),
        )
    }

    private const val Channel = "planner"
}

/** an alarm went off */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) { intent.data?.lastPathSegment?.let(Reminders::ring) }
}

/** the phone was restarted, the app updated, the clock moved or exact alarms allowed */
class ReminderBoot : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED -> Reminders.armAll()
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED ->
                if (Build.VERSION.SDK_INT >= 31 && Reminders.exact) Reminders.armAll()
        }
    }
}
