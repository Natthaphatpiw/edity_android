package com.edity.app.employer.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.LinkButton
import com.edity.app.design.ListRow
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SampleTag
import com.edity.app.design.Space
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.hub.planner.open
import com.edity.app.market.fees
import com.edity.app.market.pct
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.StartRoute

private val Samples = listOf(
    Triple("ครีเอเตอร์ ก", "ส่งร่างแล้ว รอคุณตรวจ", TagTone.Sky),
    Triple("ครีเอเตอร์ ข", "ได้รับสินค้าแล้ว กำลังถ่าย", TagTone.Plain),
    Triple("ครีเอเตอร์ ค", "รอตอบรับคำชวน", TagTone.Plain),
    Triple("ครีเอเตอร์ ง", "โพสต์แล้ว งานจบ", TagTone.Good),
)

/** what the area gives, for someone without an account */
@Composable
internal fun EmployerIntro() {
    val nav = LocalNav.current
    val fee = fees().buyerPct
    val gives = listOf(
        Triple(DuoIcon.Search, "ให้ AI ช่วยหา", "พิมพ์บรีฟ ได้ครีเอเตอร์ไม่เกิน 5 คน พร้อมเหตุผลและจุดที่ควรเช็ก"),
        Triple(DuoIcon.Megaphone, "ลงประกาศงาน", "ครีเอเตอร์ยื่นข้อเสนอพร้อมราคามาให้เลือก ลงประกาศฟรี"),
        Triple(DuoIcon.Users, "จ้างหลายคน", "บรีฟเดียวใช้ได้ทั้งแคมเปญ ตามเลขพัสดุ ร่าง และโพสต์ของทุกคนในตารางเดียว"),
        Triple(DuoIcon.Shield, "จ่ายผ่าน Safe Pay", "เงินพักไว้กับ Edity จนงานจบ ค่าบริการ ${pct(fee)} ของค่าจ้าง"),
    )
    Page("สำหรับนายจ้าง", bottom = { PillButton("เข้าสู่ระบบเพื่อเริ่มใช้", { nav.open(StartRoute.SignIn()) }, Modifier.fillMaxWidth(), size = ButtonSize.Large) }) {
        item("lead") {
            Column(Modifier.padding(horizontal = Space.text), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Heading("หาครีเอเตอร์ที่เหมาะกับสินค้าของคุณ", style = Type.Xl2)
                Text("บอกว่าขายอะไรและอยากได้คลิปแบบไหน แล้วเลือกคนทำ ตรวจร่าง และจ่ายเงินได้ในที่เดียว", color = Palette.N700)
            }
        }
        item("sample") {
            EdityCard {
                CardHead("แคมเปญสบู่สมุนไพร") { SampleTag() }
                Text("สบู่สมุนไพร ผิวแพ้ง่าย รีวิวใช้จริง 7 วัน ห้ามพูดว่ารักษาสิว", Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp).background(Palette.NoteSky, Corner.field).padding(14.dp), style = Type.Sm)
                Samples.forEachIndexed { i, (who, state, tone) ->
                    if (i > 0) Hairline()
                    FlowRow(Modifier.fillMaxWidth().padding(vertical = 11.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        Text(who, Modifier.padding(end = 10.dp), style = Type.Base.medium)
                        Tag(state, tone = tone)
                    }
                }
            }
        }
        item("gives") {
            EdityCard {
                gives.forEachIndexed { i, (icon, title, text) -> if (i > 0) Hairline(); ListRow(title, sub = text, icon = icon) }
                LinkButton("ดูราคาและวิธีทำงาน", { nav.open(MarketRoute.ForBrands) }, Modifier.offset(x = (-8).dp))
            }
        }
    }
}
