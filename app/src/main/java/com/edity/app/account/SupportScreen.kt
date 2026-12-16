package com.edity.app.account

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.BuildConfig
import com.edity.app.core.AppConfig
import com.edity.app.core.media.openLink
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Tab

/** Where to ask. The address of the team comes from the server; without one there is only what the app itself can answer */
@Composable
fun SupportScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val contact = AppConfig.now.supportUrl?.ifEmpty { null }
    Page("ช่วยเหลือและติดต่อ") {
        if (contact != null) item(key = "team") {
            EdityCard {
                CardHead("ติดต่อทีม Edity", sub = "ถามเรื่องบัญชี เครดิต หรือการชำระเงินได้")
                PillButton("ติดต่อทีม Edity", { if (!context.openLink(contact)) Toasts.show("เปิดลิงก์นี้ไม่ได้") }, Modifier.padding(top = 16.dp).fillMaxWidth(), size = ButtonSize.Large)
            }
        }
        item(key = "answers") {
            EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 4.dp)) {
                ListRow("มีปัญหากับออเดอร์", sub = "เปิดออเดอร์นั้นแล้วกดแจ้งปัญหา เงินจะพักไว้จนกว่าทีมงานจะดูแล้วตัดสิน", icon = DuoIcon.Chat, onClick = { nav.openTab(Tab.Chat) })
                Hairline()
                ListRow("ข้อตกลงการใช้งาน", icon = DuoIcon.Receipt, onClick = { nav.open(AccountRoute.Terms) })
                Hairline()
                ListRow("นโยบายความเป็นส่วนตัว", icon = DuoIcon.Card, onClick = { nav.open(AccountRoute.Privacy) })
            }
        }
        item(key = "version") { Text("Edity รุ่น ${BuildConfig.VERSION_NAME}", Modifier.fillMaxWidth(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center) }
    }
}
