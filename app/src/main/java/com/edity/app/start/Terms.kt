package com.edity.app.start

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Route

/** "เมื่อสมัครสมาชิก ถือว่าคุณยอมรับ…" with both documents one tap away */
@Composable
fun TermsLine(doing: String, modifier: Modifier = Modifier) {
    val nav = LocalNav.current
    fun to(route: Route) = LinkAnnotation.Clickable("terms", TextLinkStyles(SpanStyle(Palette.SkyDeep, fontWeight = FontWeight.Medium))) { nav.open(route) }
    Text(
        buildAnnotatedString {
            append("เมื่อ$doing ถือว่าคุณยอมรับ")
            withLink(to(AccountRoute.Terms)) { append("ข้อตกลงการใช้งาน") }
            append(" และรับทราบ")
            withLink(to(AccountRoute.Privacy)) { append("นโยบายความเป็นส่วนตัว") }
        },
        modifier.padding(horizontal = 20.dp, vertical = 8.dp), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center,
    )
}
