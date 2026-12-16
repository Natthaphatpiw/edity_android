package com.edity.app.start

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.edity.app.core.session.Auth
import com.edity.app.core.state.Action
import com.edity.app.core.state.action
import com.edity.app.design.BackHandler
import com.edity.app.design.ButtonSize
import com.edity.app.design.CodeField
import com.edity.app.design.EdityTextField
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.nav.LocalNav
import com.edity.app.nav.StartRoute

/** first the address, then the code from the email together with the new password. It ends signed in */
@Composable
fun ForgotScreen(route: StartRoute.Forgot) {
    val email = field(route.email, Rules.email)
    var sent by rememberSaveable { mutableStateOf(false) }
    val send = action("send")
    if (sent) NewPassword(email.text.trim(), send) { sent = false } else AskAddress(email, send) { sent = true }
}

@Composable
private fun AskAddress(email: FieldText, send: Action, onSent: () -> Unit) {
    val nav = LocalNav.current
    fun ask() {
        if (email.check()) send.run { Auth.sendCode(email.text.trim(), Auth.Purpose.Reset); onSent() }
    }
    AuthForm("ลืมรหัสผ่าน", below = { LinkButton("จำรหัสผ่านได้แล้ว? เข้าสู่ระบบ", { nav.back() }) }) {
        Text("ใส่อีเมลที่ใช้สมัคร แล้วจะส่งรหัส 6 หลักไปให้ตั้งรหัสผ่านใหม่")
        EdityTextField(
            email.text, email::type, label = "อีเมล", placeholder = "you@example.com", error = email.error,
            keyboard = KeyboardType.Email, ime = ImeAction.Go, onIme = ::ask, autofill = ContentType.EmailAddress, enabled = !send.busy,
        )
        send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        PillButton("ส่งรหัสไปที่อีเมล", ::ask, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = send.busy)
    }
}

@Composable
private fun NewPassword(email: String, send: Action, onOtherAddress: () -> Unit) {
    val nav = LocalNav.current
    var code by rememberSaveable { mutableStateOf("") }
    val password = secret(Rules.newPassword)
    BackHandler(onBack = onOtherAddress)

    fun save() {
        if (!password.check() || code.length < 6) return
        send.run {
            Auth.resetPassword(email, code, password.text)
            Toasts.show("ตั้งรหัสผ่านใหม่แล้ว")
            nav.signedIn()
        }
    }
    AuthForm("ตั้งรหัสผ่านใหม่", below = { LinkButton("ใช้อีเมลอื่น", onOtherAddress) }) {
        Text("ส่งรหัสไปที่ $email แล้ว")
        CodeField(code, { code = it; send.error = null }, label = "รหัส 6 หลักจากอีเมล", enabled = !send.busy)
        EdityTextField(
            password.text, password::type, label = "รหัสผ่านใหม่", placeholder = "อย่างน้อย 8 ตัวอักษร", error = password.error,
            keyboard = KeyboardType.Password, ime = ImeAction.Go, onIme = ::save, autofill = ContentType.NewPassword, enabled = !send.busy,
        )
        send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        PillButton("ตั้งรหัสผ่านใหม่", ::save, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = code.length == 6, busy = send.busy)
        Resend(email, Auth.Purpose.Reset)
    }
}
