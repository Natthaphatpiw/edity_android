package com.edity.app.start

import android.os.SystemClock
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.edity.app.core.session.Auth
import com.edity.app.core.state.action
import com.edity.app.design.ButtonKind
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.Toasts
import kotlinx.coroutines.delay

/** "ส่งรหัสอีกครั้ง", once a minute. A code was sent just before this is shown */
@Composable
fun Resend(email: String, purpose: Auth.Purpose) {
    var again by rememberSaveable { mutableLongStateOf(SystemClock.elapsedRealtime() + WAIT) }
    var left by remember { mutableIntStateOf(secondsTo(again)) }
    val send = action("resend")
    LaunchedEffect(again) {
        do {
            left = secondsTo(again)
            delay(250)
        } while (left > 0)
    }
    send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
    PillButton(
        if (left > 0) "ส่งอีกครั้งได้ใน $left วินาที" else "ส่งรหัสอีกครั้ง",
        {
            send.run {
                Auth.sendCode(email, purpose)
                again = SystemClock.elapsedRealtime() + WAIT
                Toasts.show("ส่งรหัสแล้ว ดูในอีเมลของคุณ")
            }
        },
        Modifier.fillMaxWidth(), kind = ButtonKind.Quiet, enabled = left == 0, busy = send.busy,
    )
}

private const val WAIT = 60_000L
private fun secondsTo(t: Long) = ((t - SystemClock.elapsedRealtime() + 999) / 1000).toInt().coerceAtLeast(0)
