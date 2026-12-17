package com.edity.app.core.push

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.edity.app.MainActivity
import com.edity.app.R
import com.edity.app.core.AppConfig
import com.edity.app.core.Core
import com.edity.app.core.Hosts
import com.edity.app.core.net.Api
import com.edity.app.core.net.Http
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import java.util.UUID
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

class Messages : FirebaseMessagingService() {
    // Upgrade a legacy callback through register(). Never upload a legacy token as an FID.
    @Deprecated("FCM now delivers the installation ID to onRegistered")
    override fun onNewToken(token: String) {
        Core.scope.launch { RemoteAlerts.refresh() }
    }

    override fun onRegistered(installationId: String) {
        Core.scope.launch { RemoteAlerts.refresh(installationId) }
    }
    override fun onMessageReceived(message: RemoteMessage) { RemoteAlerts.notify(message.data) }
}

/** Only the installation id and the server's opaque delivery id persist. Never log or persist the Firebase installation ID here. */
object RemoteAlerts {
    val topics = mapOf("messages" to "ข้อความใหม่", "orders" to "สถานะออเดอร์", "reviews" to "ความคิดเห็นในงาน",
        "payments" to "การชำระเงิน", "invites" to "คำเชิญร่วมงาน", "ai" to "งานของ Edity")
    private val context get() = Core.context
    private val prefs by lazy { context.getSharedPreferences("edity-push", Context.MODE_PRIVATE) }
    private val install by lazy { prefs.getString("install", null) ?: UUID.randomUUID().toString().also { prefs.edit { putString("install", it) } } }
    private val mutex = Mutex()
    private val manager get() = context.getSystemService(NotificationManager::class.java)
    val available get() = AppConfig.now.features.push && FirebaseApp.getApps(context).isNotEmpty()
    var picked by mutableStateOf(emptySet<String>())
        private set
    var issue by mutableStateOf<String?>(null)
        private set
    @Serializable private data class Registration(val device: String)
    private val device get() = prefs.getString("device", null)
    private fun allowed() = manager.areNotificationsEnabled() && (Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)

    fun set(topic: String, enabled: Boolean) {
        val owner = Session.user?.id ?: return
        if (topic !in topics || (enabled && !available)) return
        picked = if (enabled) picked + topic else picked - topic
        prefs.edit { putStringSet("topics.$owner", picked) }
        refresh()
    }

    fun refresh(issued: String? = null) {
        val owner = Session.user?.id ?: return
        val credential = Session.apiToken ?: return
        picked = prefs.getStringSet("topics.$owner", null)?.toSet().orEmpty()
        if (picked.isEmpty() || !allowed()) {
            if (device != null || prefs.getBoolean("remove", false)) {
                queueRetirement(device)
                prefs.edit { remove("device"); putBoolean("remove", true) }
                stopMessaging()
                Core.scope.launch { revoke(credential) }
            }
            return
        }
        if (!available) return
        fun submit(token: String) {
            Core.scope.launch {
                mutex.withLock {
                    if (credential != Session.apiToken || owner != Session.user?.id || picked.isEmpty() || !allowed()) return@withLock
                    try {
                        val payload = json("installation" to install, "platform" to "android", "fid" to token, "topics" to picked.sorted())
                        val registration = Api.put<Registration>("/v1/me/devices", payload)
                        if (credential == Session.apiToken && picked.isNotEmpty() && allowed()) {
                            prefs.edit { putString("device", registration.device); remove("remove") }
                            issue = null
                        } else queueRetirement(registration.device)
                    } catch (_: Exception) { issue = "ยังซิงก์การแจ้งเตือนไม่สำเร็จ เปิดแอปเพื่อลองใหม่" }
                }
            }
        }
        if (issued != null) submit(issued) else {
            val messaging = FirebaseMessaging.getInstance()
            messaging.isAutoInitEnabled = true
            messaging.register().addOnFailureListener { if (credential == Session.apiToken) issue = "ลงทะเบียนไม่ได้ ลองอีกครั้งเมื่ออุปกรณ์พร้อม" }
        }
    }

    private fun queueRetirement(id: String?) {
        if (id == null) return
        val old = prefs.getStringSet("retire", null).orEmpty()
        prefs.edit { putStringSet("retire", old + id) }
    }

    // A logout never needs to keep a session token just to retry deregistration.
    suspend fun retryRetirements() = mutex.withLock {
        for (id in prefs.getStringSet("retire", null).orEmpty().toSet()) {
            val request = Request.Builder().url(Hosts.api + "/v1/me/devices/retire")
                .post(json("device" to id, "installation" to install).toString().toRequestBody(Http.Json)).build()
            if (runCatching { Http.text(request, 5).ok }.getOrDefault(false)) {
                val remaining = prefs.getStringSet("retire", null).orEmpty() - id
                prefs.edit { putStringSet("retire", remaining) }
            }
        }
    }

    private suspend fun revoke(credential: String) = mutex.withLock {
        // Capture the previous session: a logout must never unregister the next account.
        val request = Request.Builder().url(Hosts.api + "/v1/me/devices").header("Authorization", "Bearer $credential")
            .delete(json("installation" to install).toString().toRequestBody(Http.Json)).build()
        runCatching {
            if (Http.text(request, 5).ok) prefs.edit { remove("remove") }
        }
    }

    private fun stopMessaging() {
        if (FirebaseApp.getApps(context).isEmpty()) return
        FirebaseMessaging.getInstance().apply {
            isAutoInitEnabled = false
            unregister()
        }
    }

    fun clear(credential: String?) {
        val registered = picked.isNotEmpty() || device != null || prefs.getBoolean("remove", false)
        picked = emptySet()
        issue = null
        queueRetirement(device)
        prefs.edit { remove("device"); remove("last") }
        if (registered) stopMessaging()
        manager.activeNotifications.filter { it.tag == "edity-remote" }.forEach { manager.cancel(it.tag, it.id) }
        if (credential != null && registered) Core.scope.launch { revoke(credential) }
    }

    internal fun validPath(path: String) = path in setOf("/hub/videos", "/account", "/studio", "/hub/deals", "/employer/campaigns", "/employer/packs") ||
        Regex("/orders/[A-Za-z0-9_-]+").matches(path)

    @Synchronized
    fun notify(data: Map<String, String>) {
        val owner = Session.user?.id ?: return
        val topic = data["topic"] ?: return
        val id = data["id"] ?: return
        val path = data["path"] ?: return
        if (!Session.signedIn || device == null || data["device"] != device || !validPath(path) || topic !in topics ||
            !prefs.getStringSet("topics.$owner", null).orEmpty().contains(topic)) return
        val recent = prefs.getString("last", "")!!.split(',').filter { it.isNotEmpty() }
        if (id in recent) return
        val channel = "edity.$topic"
        manager.createNotificationChannel(NotificationChannel(channel, topics.getValue(topic), NotificationManager.IMPORTANCE_DEFAULT))
        val intent = Intent(context, MainActivity::class.java).setAction(Intent.ACTION_VIEW)
            .setData(("edity://" + path.removePrefix("/")).toUri()).putExtra("pushDevice", device).putExtra("pushTopic", topic)
        val tap = PendingIntent.getActivity(context, id.hashCode(), intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(context, channel).setSmallIcon(R.drawable.ic_notice)
            .setContentTitle("Edity").setContentText(data["body"] ?: topics[topic]).setContentIntent(tap)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setAutoCancel(true).setOnlyAlertOnce(true).build()
        if (!allowed() || data["device"] != device) return
        manager.notify("edity-remote", id.hashCode(), notification)
        prefs.edit { putString("last", (recent + id).takeLast(64).joinToString(",")) }
    }
    fun canOpen(intent: Intent) = !intent.hasExtra("pushDevice") ||
        (device != null && Session.signedIn && intent.getStringExtra("pushDevice") == device &&
            intent.getStringExtra("pushTopic") in prefs.getStringSet("topics.${Session.user?.id}", null).orEmpty())
}
