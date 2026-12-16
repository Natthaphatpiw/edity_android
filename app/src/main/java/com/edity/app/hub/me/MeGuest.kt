package com.edity.app.hub.me

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.ListRow
import com.edity.app.design.MoreLink
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.hub.planner.open
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import com.edity.app.nav.StartRoute

/** what an account gives, for someone without one */
internal fun LazyListScope.meGuest(nav: Nav) {
    item("hello") {
        SkyCard {
            Heading("ที่ทำงานของคุณบน Edity", style = Type.Xl2)
            Text("ตัดคลิปเสร็จแล้ว ส่งให้แบรนด์ตรวจ เก็บเงิน และหางานถัดไปได้จากที่นี่ เริ่มใช้ฟรี", Modifier.padding(top = 4.dp), color = Palette.N700)
            PillButton("เข้าสู่ระบบหรือสมัคร", { nav.open(StartRoute.SignIn()) }, Modifier.fillMaxWidth().padding(top = 18.dp), size = ButtonSize.Large)
        }
    }
    item("gives") {
        EdityCard {
            CardHead("สำหรับครีเอเตอร์") { MoreLink({ nav.open(MarketRoute.ForCreators) }, "วิธีใช้และราคา") }
            Column(Modifier.padding(top = 6.dp)) {
                HubGives.forEachIndexed { i, (icon, title, text) ->
                    if (i > 0) Hairline()
                    ListRow(title, sub = text, icon = icon)
                }
            }
        }
    }
    item("brands") {
        EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) { ListRow("สำหรับแบรนด์และนายจ้าง", sub = "หาครีเอเตอร์ ลงประกาศงาน และจ่ายผ่าน Safe Pay", icon = DuoIcon.Store, onClick = { nav.open(MarketRoute.ForBrands) }) }
    }
}

/** Creator Hub in the words used wherever it is introduced */
internal val HubGives = listOf(
    Triple(DuoIcon.ChatCheck, "ส่งคลิปให้ตรวจ", "ลูกค้าเปิดลิงก์แล้วปักคอมเมนต์ตามวินาที คลิปมีลายน้ำจนกว่างานจะผ่าน"),
    Triple(DuoIcon.User, "มีเดียคิท", "หน้าเดียวรวมคลิป เรต และปุ่มขอใบเสนอราคา แปะลิงก์ไว้หน้าโปรไฟล์ได้"),
    Triple(DuoIcon.Calendar, "แพลนเนอร์", "บทพูดก่อนถ่าย วันโพสต์ และดีลกับแบรนด์ ตั้งแต่ทักมาจนได้เงิน"),
    Triple(DuoIcon.Coin, "การเงินและภาษี", "รู้ว่าใครยังไม่จ่าย ออกใบเสนอราคา ใบแจ้งหนี้ และเก็บใบ 50 ทวิ"),
)
