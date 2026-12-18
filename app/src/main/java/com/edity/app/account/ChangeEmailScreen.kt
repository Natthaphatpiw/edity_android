package com.edity.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.edity.app.core.state.action
import com.edity.app.core.upload.address
import com.edity.app.core.upload.text
import com.edity.app.design.BackHandler
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.CodeField
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.nav.LocalNav
import com.edity.app.shared.Checks
import com.edity.app.shared.needed
import com.edity.app.start.FieldText
import com.edity.app.start.field
import kotlinx.coroutines.delay

/** A code goes to the new address, and the old one works until the code is typed */
@Composable
fun ChangeEmailScreen() {
    val now = Session.user?.email.orEmpty()
    val email = field("", Checks.email.needed())
    var sentTo by rememberSaveable { mutableStateOf<String?>(null) }
    val send = action("send")
    fun ask() {
        if (email.check() && email.address != now) send.run { requestEmailChange(email.address); sentTo = email.address }
    }
    FormPage("เปลี่ยนอีเมล") {
        val to = sentTo
        if (to != null) return@FormPage NewAddress(to) { sentTo = null }
        EdityCard {
            Text("อีเมลตอนนี้", style = Type.Sm, color = Palette.Ink2)
            Text(now, Modifier.padding(bottom = 18.dp))
            EdityTextField(
                email.text, { email.type(it); send.error = null }, label = "อีเมลใหม่", placeholder = "you@example.com", error = email.error ?: send.error?.message, check = email.rule, asked = email.asked,
                keyboard = KeyboardType.Email, ime = ImeAction.Go, onIme = ::ask, autofill = ContentType.EmailAddress, enabled = !send.busy,
            )
            PillButton("ส่งรหัสไปที่อีเมลใหม่", ::ask, Modifier.padding(top = 18.dp).fillMaxWidth(), size = ButtonSize.Large, enabled = email.text.isNotBlank() && email.address != now, busy = send.busy)
        }
    }
}

private val FieldText.address get() = text.trim().lowercase()

private suspend fun requestEmailChange(to: String) { Auth.withSession("POST", "/email-otp/request-email-change", json("newEmail" to to)) }

@Composable
private fun NewAddress(email: String, onOther: () -> Unit) {
    val nav = LocalNav.current
    var code by rememberSaveable { mutableStateOf("") }
    val confirm = action("confirm")
    fun send(digits: String) = confirm.run {
        try {
            Auth.withSession("POST", "/email-otp/change-email", json("newEmail" to email, "otp" to digits))
            Session.refresh()
            Toasts.show("เปลี่ยนอีเมลแล้ว")
            nav.back()
        } catch (e: ApiException) {
            if (!e.offline) code = ""
            throw e
        }
    }
    BackHandler(onBack = onOther)
    EdityCard {
        CardHead("ยืนยันอีเมลใหม่", sub = "ใส่รหัสที่ส่งไปที่ $email เพื่อเปลี่ยนอีเมล")
        Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            CodeField(code, { code = it; confirm.error = null }, label = "รหัส 6 หลักจากอีเมล", error = confirm.error?.message, enabled = !confirm.busy, onFull = ::send)
            PillButton("ยืนยันรหัส", { send(code) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = code.length == 6, busy = confirm.busy)
            SendAgain { requestEmailChange(email) }
            LinkButton("ใช้อีเมลอื่น", onOther, Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

/** once a minute, as on the sign-in screens, whose button only knows the codes for signing in */
@Composable
private fun SendAgain(send: suspend () -> Unit) {
    val again = action("send again")
    var left by rememberSaveable { mutableIntStateOf(60) }
    LaunchedEffect(left) { if (left > 0) { delay(1000); left-- } }
    again.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
    PillButton(if (left > 0) "ส่งอีกครั้งได้ใน $left วินาที" else "ส่งรหัสอีกครั้ง", { again.run { send(); left = 60; Toasts.show("ส่งรหัสแล้ว ดูในอีเมลของคุณ") } }, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet, enabled = left == 0, busy = again.busy)
}
