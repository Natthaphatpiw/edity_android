package com.edity.app.start

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Auth
import com.edity.app.core.state.action
import com.edity.app.design.ButtonKind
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
fun SignInScreen(route: StartRoute.SignIn) {
    val nav = LocalNav.current
    val email = field(route.email, Checks.email.needed())
    val password = secret(Checks.filled)
    val send = action("sign in")
    val mail = action("mail")

    fun codeTo(purpose: Auth.Purpose) = nav.open(StartRoute.Code(email.text.trim(), purpose))
    fun signIn() {
        if (!(email.check() and password.check())) return
        send.run {
            try {
                Auth.signIn(email.text.trim(), password.text)
                nav.welcomeIn()
            } catch (e: ApiException) {
                // the server has just mailed a code to prove the address with
                if (e.code == "EMAIL_NOT_VERIFIED") codeTo(Auth.Purpose.Verify) else throw e
            }
        }
    }

    AuthForm(
        "เข้าสู่ระบบ",
        below = {
            LinkButton("ยังไม่มีบัญชี? สมัครสมาชิก", { nav.replace(StartRoute.SignUp(email.text.trim())) })
            TermsLine("เข้าสู่ระบบ")
        },
    ) {
        GoogleFirst()
        EdityTextField(email.text, email::type, label = "อีเมล", placeholder = "you@example.com", error = email.error, check = email.rule, asked = email.asked, keyboard = KeyboardType.Email, autofill = ContentType.Username + ContentType.EmailAddress, enabled = !send.busy)
        Column(horizontalAlignment = Alignment.End) {
            EdityTextField(
                password.text, password::type, label = "รหัสผ่าน", placeholder = "รหัสผ่านของคุณ", error = password.error, check = password.rule, asked = password.asked,
                keyboard = KeyboardType.Password, ime = ImeAction.Go, onIme = ::signIn, autofill = ContentType.Password, enabled = !send.busy,
            )
            LinkButton("ลืมรหัสผ่าน?", { nav.open(StartRoute.Forgot(email.text.trim())) })
        }
        (send.error ?: mail.error)?.let { Notice(it.message, tone = NoticeTone.Bad) }
        PillButton(if (send.busy) "กำลังเข้าสู่ระบบ" else "เข้าสู่ระบบ", ::signIn, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = send.busy)
        PillButton(
            "รับรหัสทางอีเมลแทน",
            { if (email.check()) mail.run { Auth.sendCode(email.text.trim(), Auth.Purpose.SignIn); codeTo(Auth.Purpose.SignIn) } },
            Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, busy = mail.busy,
        )
    }
}
