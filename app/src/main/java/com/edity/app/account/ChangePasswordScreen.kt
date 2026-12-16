package com.edity.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Auth
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.core.upload.text
import com.edity.app.design.BackHandler
import com.edity.app.design.ButtonSize
import com.edity.app.design.CodeField
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.LinkButton
import com.edity.app.design.Loaded
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Skeleton
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.nav.LocalNav
import com.edity.app.start.FieldText
import com.edity.app.start.Resend
import com.edity.app.start.Rules
import com.edity.app.start.secret

/** A new password. An account made with Google or an emailed code has none yet: the code from the email sets the first one */
@Composable
fun ChangePasswordScreen() {
    val has = resource("has password", on = "ways in") { waysIn().any { it.isPassword } }
    var byEmail by rememberSaveable { mutableStateOf(false) }
    FormPage("เปลี่ยนรหัสผ่าน") {
        Loaded(has, skeleton = { Skeleton(Modifier.fillMaxWidth().height(280.dp), Corner.card) }) { known ->
            if (known && !byEmail) KnownPassword { byEmail = true } else {
                BackHandler(known) { byEmail = false }
                PasswordByEmail(first = !known)
            }
        }
    }
}

@Composable
private fun KnownPassword(onForgot: () -> Unit) {
    val nav = LocalNav.current
    val old = retain("old password") { FieldText("", Rules.filled) }
    val new = secret(Rules.newPassword)
    val save = action("save password")
    fun send() {
        if (!old.check() or !new.check()) return
        save.run {
            try {
                Auth.withSession("POST", "/change-password", json("currentPassword" to old.text, "newPassword" to new.text, "revokeOtherSessions" to true))
            } catch (e: ApiException) {
                if (e.code != "INVALID_PASSWORD") throw e
                old.error = e.message
                return@run
            }
            Toasts.show("เปลี่ยนรหัสผ่านแล้ว")
            nav.back()
        }
    }
    EdityCard {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            EdityTextField(old.text, old::type, label = "รหัสผ่านปัจจุบัน", placeholder = "รหัสผ่านที่ใช้อยู่ตอนนี้", error = old.error, keyboard = KeyboardType.Password, autofill = ContentType.Password, enabled = !save.busy)
            NewPasswordField(new, enabled = !save.busy, onGo = ::send)
            Text("เครื่องอื่นที่เข้าสู่ระบบอยู่จะถูกออกจากระบบ", style = Type.Sm, color = Palette.Ink2)
            save.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
            PillButton("เปลี่ยนรหัสผ่าน", ::send, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy)
            LinkButton("จำรหัสผ่านปัจจุบันไม่ได้", onForgot, Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun NewPasswordField(new: FieldText, enabled: Boolean, onGo: () -> Unit) = EdityTextField(
    new.text, new::type, label = "รหัสผ่านใหม่", placeholder = "อย่างน้อย 8 ตัวอักษร", error = new.error,
    keyboard = KeyboardType.Password, ime = ImeAction.Go, onIme = onGo, autofill = ContentType.NewPassword, enabled = enabled,
)

@Composable
private fun PasswordByEmail(first: Boolean) {
    val nav = LocalNav.current
    val email = Session.user?.email.orEmpty()
    var sent by rememberSaveable { mutableStateOf(false) }
    var code by rememberSaveable { mutableStateOf("") }
    val new = secret(Rules.newPassword)
    val send = action("reset")
    fun save() {
        if (!new.check() || code.length < 6) return
        send.run {
            // a reset ends every session, this one too, and signs in here again
            Auth.resetPassword(email, code, new.text)
            Changes.tell("ways in")
            Toasts.show("ตั้งรหัสผ่านใหม่แล้ว")
            nav.back()
        }
    }
    EdityCard {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(if (first) "บัญชีนี้ยังไม่มีรหัสผ่าน ขอรหัสทางอีเมลเพื่อตั้งรหัสผ่านได้" else "ขอรหัสทางอีเมลเพื่อตั้งรหัสผ่านใหม่")
            if (sent) {
                Text("ส่งรหัสไปที่ $email แล้ว", style = Type.Sm, color = Palette.Ink2)
                CodeField(code, { code = it; send.error = null }, label = "รหัส 6 หลักจากอีเมล", enabled = !send.busy)
                NewPasswordField(new, enabled = !send.busy, onGo = ::save)
            }
            send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
            if (sent) {
                PillButton("ตั้งรหัสผ่านใหม่", ::save, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = code.length == 6, busy = send.busy)
                Resend(email, Auth.Purpose.Reset)
            } else PillButton("ส่งรหัสไปที่อีเมล", { send.run { Auth.sendCode(email, Auth.Purpose.Reset); sent = true } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = send.busy)
        }
    }
}
