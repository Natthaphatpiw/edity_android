package com.edity.app.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.input.ImeAction
import com.edity.app.core.net.json
import com.edity.app.core.session.Auth
import com.edity.app.core.session.Session
import com.edity.app.core.state.action
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.PillButton
import com.edity.app.design.Toasts
import com.edity.app.nav.LocalNav

@Composable
fun ChangeNameScreen() {
    val nav = LocalNav.current
    val now = Session.user?.name.orEmpty()
    var name by rememberSaveable { mutableStateOf(now) }
    val save = action("save name")
    val ready = name.isNotBlank() && name.trim() != now
    fun send() {
        if (ready) save.run {
            Auth.withSession("POST", "/update-user", json("name" to name.trim()))
            Session.refresh()
            Toasts.show("บันทึกโปรไฟล์แล้ว")
            nav.back()
        }
    }
    FormPage("ชื่อที่แสดง", bottom = { PillButton("บันทึก", ::send, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = ready, busy = save.busy) }) {
        EdityCard { EdityTextField(name, { name = it; save.error = null }, label = "ชื่อที่แสดง", error = save.error?.message, maxLength = 60, ime = ImeAction.Done, onIme = ::send, autofill = ContentType.PersonFullName) }
    }
}
