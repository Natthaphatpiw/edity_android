package com.edity.app.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.Session
import com.edity.app.core.state.retain
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.Star
import com.edity.app.design.Toasts
import com.edity.app.nav.Nav
import com.edity.app.shared.Check
import com.edity.app.shared.PasswordMeter

/** the page all sign-in steps share: น้อง Edity looking over a card with the fields, and [below] it what else one can do */
@Composable
fun AuthForm(title: String, below: @Composable ColumnScope.() -> Unit = {}, card: @Composable ColumnScope.() -> Unit) = FormPage(title) {
    Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().align(Alignment.CenterHorizontally), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.TopCenter) {
            Star(size = 108.dp)
            EdityCard(Modifier.padding(top = 84.dp)) { Column(verticalArrangement = Arrangement.spacedBy(16.dp), content = card) }
        }
        Column(Modifier.padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, content = below)
    }
}

/** A text being typed with its [rule]. The field itself decides when to say what is wrong ([asked], and `check` in [EdityTextField]) */
class FieldText(start: String, val rule: Check, asked: Boolean = false) {
    var text by mutableStateOf(start)
        private set
    /** the button was pressed, so nothing is held back any more */
    var asked by mutableStateOf(asked)
        private set
    /** what the server said about it; gone with the next letter */
    var error: String? by mutableStateOf(null)

    fun type(next: String) {
        text = next
        error = null
    }

    /** for the button: true when it may be sent */
    fun check(): Boolean {
        asked = true
        return rule(text) == null
    }
}

@Composable
fun field(start: String = "", rule: Check): FieldText = rememberSaveable(
    saver = listSaver({ listOf(it.text, it.asked) }, { FieldText(it[0] as String, rule, it[1] as Boolean) }),
) { FieldText(start, rule) }

/** for a password: lives through rotation like [field], but is never written into the saved state */
@Composable
fun secret(rule: Check): FieldText = retain("password") { FieldText("", rule) }

/** the field for a new password, with the meter under it */
@Composable
internal fun NewPasswordField(password: FieldText, label: String, enabled: Boolean, onGo: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    EdityTextField(
        password.text, password::type, label = label, placeholder = "อย่างน้อย 8 ตัวอักษร", error = password.error, check = password.rule, asked = password.asked,
        keyboard = KeyboardType.Password, ime = ImeAction.Go, onIme = onGo, autofill = ContentType.NewPassword, enabled = enabled,
    )
    PasswordMeter(password.text)
}

/** closes the sign-in screens and says how many credits a new account got */
fun Nav.welcomeIn() {
    Session.welcomeCredits?.let { Toasts.show("สมัครเรียบร้อย ได้เครดิตฟรี $it เครดิต") }
    Session.welcomeCredits = null
    signedIn()
}
