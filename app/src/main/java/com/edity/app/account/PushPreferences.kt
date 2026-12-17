package com.edity.app.account

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import android.os.Build
import android.provider.Settings
import com.edity.app.core.media.forResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.edity.app.core.push.RemoteAlerts
import com.edity.app.design.*

@Composable
fun PushPreferences() {
    val ctx = LocalContext.current
    var requested by rememberSaveable { mutableStateOf<String?>(null) }
    var denied by remember { mutableStateOf(false) }
    val ask = forResult(remember { ActivityResultContracts.RequestPermission() }) { granted ->
        denied = !granted
        if (granted) requested?.let { RemoteAlerts.set(it, true) }
        requested = null
    }
    val available = RemoteAlerts.available
    Text(if (available) "เลือกเรื่องที่อยากให้แจ้งบนเครื่องนี้" else "ยังไม่เปิดแจ้งเตือนจากระบบ ตั้งเตือนในแพลนเนอร์ได้ตามปกติ",
        modifier = Modifier.padding(vertical = 12.dp), style = Type.Sm, color = Palette.Ink2)
    if (available || RemoteAlerts.picked.isNotEmpty()) {
        RemoteAlerts.topics.forEach { (key, title) ->
            val selected = key in RemoteAlerts.picked
            SwitchRow(title, selected, { enabled ->
                if (enabled && Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    requested = key
                    ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else RemoteAlerts.set(key, enabled)
            }, enabled = selected || available)
        }
        if (denied || !ctx.getSystemService(android.app.NotificationManager::class.java).areNotificationsEnabled()) {
            LinkButton("อนุญาตการแจ้งเตือนในการตั้งค่า", { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, ("package:" + ctx.packageName).toUri())) })
        }
        RemoteAlerts.issue?.let { Text(it, style = Type.Sm) }
    }
}
