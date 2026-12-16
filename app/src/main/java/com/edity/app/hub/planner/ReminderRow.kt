package com.edity.app.hub.planner

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.core.media.forResult
import com.edity.app.design.DuoIcon
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.shared.PickSheet
import kotlinx.coroutines.launch

/** A reminder on this phone, for an item that has a day. The permission is asked for when the first one is set */
@Composable
internal fun ReminderRow(item: PlannerItem, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val timed = item.time != null
    val at = Reminders.of(item.id)
    var refused by rememberSaveable { mutableStateOf(false) }
    var wanted by rememberSaveable { mutableStateOf<RemindAt?>(null) }
    var open by rememberSaveable { mutableStateOf(false) }
    fun allowed() = NotificationManagerCompat.from(context).areNotificationsEnabled()
    fun settle() {
        refused = !allowed()
        if (!refused) wanted?.let { Reminders.set(item, it) }
        wanted = null
    }
    val ask = forResult(remember { ActivityResultContracts.RequestPermission() }) { settle() }
    var exact by remember { mutableStateOf(Reminders.exact) }
    // back from the system's settings with something switched on
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { if (refused && allowed()) refused = false; exact = Reminders.exact }

    val usable = item.day != null && item.status != PlannerStatuss.POSTED
    Column(modifier) {
        ListRow(
            "เตือนในเครื่องนี้", icon = DuoIcon.Bell, enabled = usable, chevron = usable,
            sub = when {
                item.status == PlannerStatuss.POSTED -> "โพสต์แล้ว ไม่ต้องเตือน"
                item.day == null -> "ใส่วันที่ก่อน จึงตั้งเตือนได้"
                at == null -> "ยังไม่ได้ตั้ง"
                else -> Reminders.moment(item, at)?.let { "จะเตือน ${thDate(it.toOffsetDateTime().toString(), withTime = true)}" } ?: "เลยเวลาเตือนแล้ว"
            },
            onClick = { open = true },
        )
        if (refused) Notice("ยังเตือนไม่ได้ เพราะปิดการแจ้งเตือนของ Edity ไว้", Modifier.padding(top = 6.dp), NoticeTone.Warn, "เปิด") {
            val settings = if (Build.VERSION.SDK_INT >= 26) Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName) else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
            runCatching { context.startActivity(settings) }
        }
        if (!exact && !refused && at != null && Reminders.moment(item, at) != null) Notice("เครื่องนี้อาจเตือนช้าไปบ้าง ถ้าอยากให้ตรงเวลา เปิดสิทธิ์นาฬิกาปลุกให้ Edity", Modifier.padding(top = 6.dp), NoticeTone.Sky, "เปิดสิทธิ์") {
            if (Build.VERSION.SDK_INT >= 31) runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.fromParts("package", context.packageName, null))) }
        }
    }
    val options: List<Pair<RemindAt?, String>> = listOf(null to "ไม่เตือน") + RemindAt.entries.filter { timed || it != RemindAt.Hour }.map { it to it.label(timed) }
    PickSheet(open, { open = false }, "เตือนในเครื่องนี้", options, at, { pick ->
        if (pick == null) { refused = false; Reminders.set(item, null) } else {
            wanted = pick
            if (!allowed() && Build.VERSION.SDK_INT >= 33) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else settle()
        }
    })
}
