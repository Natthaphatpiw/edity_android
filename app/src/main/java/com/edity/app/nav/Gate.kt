package com.edity.app.nav

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.Session
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.kept

/** the sheet of [Nav.withAccount] */
@Composable
internal fun Gate(nav: Nav) {
    val why = kept(nav.asking)?.why
    val again = Session.ended
    BottomSheet(
        nav.asking != null,
        onClose = { nav.asking = null },
        title = if (again) "เข้าสู่ระบบอีกครั้ง" else "เข้าสู่ระบบก่อน",
        bottom = {
            PillButton("เข้าสู่ระบบ", { nav.goSignIn(StartRoute.SignIn()) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            if (!again) PillButton("สมัครสมาชิก", { nav.goSignIn(StartRoute.SignUp()) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) {
        Text(if (again) "เข้าสู่ระบบอีกครั้งเพื่อทำต่อ แล้วกลับมาที่หน้านี้ได้เลย" else "ใช้บัญชี Edity เพื่อ${why ?: "ทำขั้นตอนนี้ต่อ"} เข้าสู่ระบบแล้วกลับมาที่หน้านี้ได้เลย", Modifier.padding(bottom = 8.dp))
    }
}
