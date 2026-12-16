package com.edity.app.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.Session
import com.edity.app.core.state.retain
import com.edity.app.design.EdityCard
import com.edity.app.design.FormPage
import com.edity.app.design.Star
import com.edity.app.design.Toasts
import com.edity.app.nav.Nav

/** the page all sign-in steps share: น้อง Edity looking over a card with the fields, and [below] it what else one can do */
@Composable
fun AuthForm(title: String, below: @Composable ColumnScope.() -> Unit = {}, card: @Composable ColumnScope.() -> Unit) = FormPage(title) {
    Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().align(Alignment.CenterHorizontally), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.TopCenter) {
            Star(size = 150.dp)
            EdityCard(Modifier.padding(top = 112.dp)) { Column(verticalArrangement = Arrangement.spacedBy(16.dp), content = card) }
        }
        Column(Modifier.padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, content = below)
    }
}

/** a text being typed, and what is wrong with it. The complaint shows after the first try to send, and goes while typing */
class FieldText(start: String, private val rule: (String) -> String?) {
    var text by mutableStateOf(start)
        private set
    var error: String? by mutableStateOf(null)

    fun type(next: String) {
        text = next
        error = null
    }

    fun check(): Boolean {
        error = rule(text)
        return error == null
    }
}

@Composable
fun field(start: String = "", rule: (String) -> String?): FieldText = rememberSaveable(
    saver = Saver({ it.text }, { FieldText(it, rule) }),
) { FieldText(start, rule) }

/** for a password: lives through rotation like [field], but is never written into the saved state */
@Composable
fun secret(rule: (String) -> String?): FieldText = retain("password") { FieldText("", rule) }

object Rules {
    val email = { v: String ->
        when {
            v.isBlank() -> "กรอกช่องนี้ก่อน"
            !Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}").matches(v.trim()) -> "อีเมลดูไม่ถูกต้อง"
            else -> null
        }
    }
    val filled = { v: String -> if (v.isBlank()) "กรอกช่องนี้ก่อน" else null }
    val newPassword = { v: String ->
        when {
            v.isEmpty() -> "กรอกช่องนี้ก่อน"
            v.length < 8 -> "ต้องยาวอย่างน้อย 8 ตัวอักษร"
            v.length > 128 -> "ยาวได้ไม่เกิน 128 ตัวอักษร"
            else -> null
        }
    }
}

/** closes the sign-in screens and says how many credits a new account got */
fun Nav.welcomeIn() {
    Session.welcomeCredits?.let { Toasts.show("สมัครเรียบร้อย ได้เครดิตฟรี $it เครดิต") }
    Session.welcomeCredits = null
    signedIn()
}
