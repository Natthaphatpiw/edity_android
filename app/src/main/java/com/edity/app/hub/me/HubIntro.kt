package com.edity.app.hub.me

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.LinkButton
import com.edity.app.design.ListRow
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.hub.planner.open
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.StartRoute

/** what Creator Hub gives, for someone without an account */
@Composable
internal fun HubIntro() {
    val nav = LocalNav.current
    Page("Creator Hub", bottom = { PillButton("เข้าสู่ระบบเพื่อเริ่มใช้", { nav.open(StartRoute.SignIn()) }, Modifier.fillMaxWidth(), size = ButtonSize.Large) }) {
        item("lead") {
            Column(Modifier.padding(horizontal = Space.text), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Heading("ที่ทำงานของครีเอเตอร์", style = Type.Xl2)
                Text("ตัดคลิปเสร็จแล้ว ส่งให้แบรนด์ตรวจ เก็บเงิน และหางานถัดไปได้จากที่นี่ เริ่มใช้ฟรี", color = Palette.N700)
            }
        }
        item("gives") {
            EdityCard {
                HubGives.forEachIndexed { i, (icon, title, text) -> if (i > 0) Hairline(); ListRow(title, sub = text, icon = icon) }
                LinkButton("ดูวิธีใช้และราคา", { nav.open(MarketRoute.ForCreators) }, Modifier.offset(x = (-8).dp))
            }
        }
    }
}
