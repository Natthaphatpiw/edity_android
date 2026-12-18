package com.edity.app.start

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.KeyboardType
import com.edity.app.core.session.Auth
import com.edity.app.core.state.action
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityTextField
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.nav.LocalNav
import com.edity.app.nav.StartRoute
import com.edity.app.shared.Checks
import com.edity.app.shared.needed

@Composable
fun SignUpScreen(route: StartRoute.SignUp) {
    val nav = LocalNav.current
    val name = field(rule = Checks.filled)
    val email = field(route.email, Checks.email.needed())
    val password = secret(Checks.newPassword)
    val send = action("send")

    fun signUp() {
        if (!(name.check() and email.check() and password.check())) return
        send.run {
            Auth.signUp(name.text.trim(), email.text.trim(), password.text)
            nav.open(StartRoute.Code(email.text.trim(), Auth.Purpose.Verify))
        }
    }

    AuthForm(
        "สมัครสมาชิก",
        below = {
            LinkButton("มีบัญชีอยู่แล้ว? เข้าสู่ระบบ", { nav.replace(StartRoute.SignIn(email.text.trim())) })
            TermsLine("สมัครสมาชิก")
        },
    ) {
        signupBonus()?.let { Notice("สมัครใหม่ได้ $it เครดิตฟรี ไว้ให้ AI ตัดคลิป") }
        GoogleFirst()
        EdityTextField(name.text, name::type, label = "ชื่อที่แสดง", placeholder = "เช่น มายด์ รีวิวทุกอย่าง", error = name.error, check = name.rule, asked = name.asked, maxLength = 80, autofill = ContentType.PersonFullName, enabled = !send.busy)
        EdityTextField(email.text, email::type, label = "อีเมล", placeholder = "you@example.com", error = email.error, check = email.rule, asked = email.asked, keyboard = KeyboardType.Email, autofill = ContentType.NewUsername + ContentType.EmailAddress, enabled = !send.busy)
        NewPasswordField(password, "รหัสผ่าน", enabled = !send.busy, onGo = ::signUp)
        send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        PillButton(if (send.busy) "กำลังสมัคร" else "สมัครสมาชิก", ::signUp, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = send.busy)
    }
}
