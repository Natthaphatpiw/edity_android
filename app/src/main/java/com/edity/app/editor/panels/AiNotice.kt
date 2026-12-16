package com.edity.app.editor.panels

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.Session
import com.edity.app.design.Fill
import com.edity.app.design.LinkButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav

/** The AI tools need an account with credits. Cutting by hand works without one. [what] begins the sentence */
@Composable
internal fun AiNotice(what: String) {
    val nav = LocalNav.current
    val user = Session.user
    val (text, action) = when {
        !Session.signedIn -> "$what ต้องเข้าสู่ระบบก่อน สมัครใหม่ได้เครดิตฟรี งานในหน้านี้บันทึกในเครื่องไว้แล้ว ส่วนการตัดต่อเองใช้ได้โดยไม่ต้องมีบัญชี" to "เข้าสู่ระบบหรือสมัครฟรี"
        user == null || user.status == "trial" -> return
        user.status == "suspended" -> "บัญชีนี้ถูกพักการใช้ AI ไว้ ติดต่อทีม Edity ระหว่างนี้ตัดต่อเองได้ตามปกติ" to "ดูเครดิต"
        user.credits <= 0 -> "เครดิตหมดแล้ว AI จะทำงานต่อเมื่อเติมเครดิต ระหว่างนี้ตัดต่อเองได้ตามปกติ" to "ดูเครดิต"
        else -> return
    }
    Fill(padding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)) {
        Text(text, style = Type.Sm)
        LinkButton(action, { if (Session.signedIn) nav.open(AccountRoute.Credits) else nav.withAccount { } }, Modifier.offset(x = (-8).dp))
    }
}
