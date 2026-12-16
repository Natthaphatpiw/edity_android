package com.edity.app.start

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Auth
import com.edity.app.core.state.action
import com.edity.app.design.ButtonSize
import com.edity.app.design.CodeField
import com.edity.app.design.LinkButton
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.nav.LocalNav
import com.edity.app.nav.StartRoute

/** the six digits from the email. The last one sends them */
@Composable
fun CodeScreen(route: StartRoute.Code) {
    val nav = LocalNav.current
    var code by rememberSaveable { mutableStateOf("") }
    val send = action("send")

    fun confirm(digits: String) = send.run {
        try {
            if (route.purpose == Auth.Purpose.Verify) Auth.verifyEmail(route.email, digits) else Auth.signInWithCode(route.email, digits)
            nav.welcomeIn()
        } catch (e: ApiException) {
            if (!e.offline) code = ""
            throw e
        }
    }

    AuthForm(
        if (route.purpose == Auth.Purpose.Verify) "ยืนยันอีเมล" else "รหัสทางอีเมล",
        below = { LinkButton("ใช้อีเมลอื่น", { nav.back() }) },
    ) {
        Text("ส่งรหัสไปที่ ${route.email} แล้ว")
        CodeField(code, { code = it; send.error = null }, label = "รหัส 6 หลักจากอีเมล", error = send.error?.message, enabled = !send.busy, onFull = ::confirm)
        PillButton("ยืนยันรหัส", { confirm(code) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = code.length == 6, busy = send.busy)
        Resend(route.email, route.purpose)
    }
}
