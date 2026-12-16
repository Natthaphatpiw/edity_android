package com.edity.app.market.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.format.clock
import com.edity.app.core.format.fileSize
import com.edity.app.core.format.number
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SampleTag
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.Video
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.rememberVideo
import com.edity.app.design.semibold
import com.edity.app.market.Points
import com.edity.app.market.fees
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Tab

/** What Edity does for someone who makes clips, from filming to the money, and what it costs */
@Composable
fun ForCreatorsScreen() {
    val nav = LocalNav.current
    val fees = fees()
    val digital = AppConfig.now.features.digitalSales
    AboutPage(
        "สำหรับครีเอเตอร์", "ถ่ายอย่างเดียว ที่เหลือโยนให้ Edity", "ตัดคลิปตามสไตล์คุณ ส่งลิงก์ให้แบรนด์ตรวจ แล้วตามเก็บเงินให้ครบ ในบัญชีเดียว", "หนึ่งคลิป ตั้งแต่ถ่ายจนได้เงิน",
        listOf(
            "ถ่าย" to "ให้ Edity เขียนบทกับช่วงเปิด 3 แบบ เตือนคำที่เสี่ยงโดนปิดตะกร้า แล้วอ่านจากจอตอนถ่าย",
            "ให้ AI ตัด" to "ส่งฟุตเทจดิบกับคลิปที่ชอบ ได้คลิปพร้อมซับ เสียง และจังหวะแบบเดียวกัน",
            "ส่งให้ตรวจ" to "ลูกค้าปักคอมเมนต์ตามวินาที แล้วกดให้ Edity ช่วยแก้ตามคอมเมนต์",
            "เก็บเงิน" to "ออกใบเสนอราคาและใบแจ้งหนี้ รู้ว่าใครค้างจ่ายเกิน 15 วัน พร้อมข้อความทวง",
            "ได้งานต่อ" to "มีเดียคิทโชว์คลิปกับเรต คลิปเดิมแตกเป็น 3 แบบเปิดไว้ขายแบรนด์ยิงแอด",
        ),
        sample = { DraftSample() },
        bottom = {
            PillButton("ตัดคลิปแรก", { nav.openTab(Tab.Edity) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            PillButton("เปิด Creator Hub", { nav.open(HubRoute.HubHome) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) { c ->
        val small = c.creditPacks.minByOrNull { it.priceThb }?.takeIf { digital }
        item(key = "free") {
            EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 6.dp)) {
                PriceLink("ฟรี", baht(0.0), "คลังวิดีโอ ลิงก์ตรวจงาน มีเดียคิท และแพลนเนอร์ มีคนจ้างผ่าน Edity ค่าบริการ ${pct(fees.creatorPct)} ของค่าจ้าง") { nav.open(HubRoute.HubHome) }
                if (small != null) {
                    Hairline()
                    PriceLink("เติมเครดิต AI", "เริ่ม ${baht(small.priceThb)}", "${number(small.credits)} เครดิต จ่ายผ่าน PromptPay ใช้เฉพาะตอนให้ AI ทำงาน") { nav.open(MarketRoute.Checkout("credits")) }
                }
            }
        }
        if (digital) item(key = "pro") {
            val pro = c.proPlan
            SkyCard {
                Text("Pro", style = Type.Base.medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberText(baht(pro.priceThb), Modifier.alignByBaseline(), style = Type.Xl2)
                    Text("ต่อ 30 วัน", Modifier.alignByBaseline(), color = Palette.N700)
                }
                Points(
                    listOf("${number(pro.monthlyCredits)} เครดิต AI ทุกเดือน", "คลัง ${fileSize(pro.storageBytes)}", "เอกสารการเงินและภาษี", "ค่าบริการเหลือ ${pct(pro.creatorFeePct ?: fees.creatorProPct)}"),
                    Modifier.padding(vertical = 14.dp),
                )
                PillButton("เทียบแพ็กเกจ", { nav.open(HubRoute.HubPlan) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            }
        }
    }
}

private val Pins = listOf(Triple(1.0, 0.14f, "ขึ้นชื่อแบรนด์ให้ชัดกว่านี้"), Triple(4.0, 0.49f, "ราคาโปรเหลือ 199 แล้วนะคะ"), Triple(6.0, 0.77f, "ตรงนี้ชอบมาก ไม่ต้องแก้"))

/** an example of a draft with a client's comments on it, marked as one; the times fit the 8 seconds of the sample clip */
@Composable
private fun DraftSample() {
    val video = rememberVideo("/brand/tpl/perfume-notes.mp4")
    EdityCard {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Video(video, Modifier.fillMaxWidth().aspectRatio(9f / 16f), poster = "/brand/tpl/perfume-notes.jpg", crop = true)
                BoxWithConstraints(Modifier.fillMaxWidth().height(16.dp).clearAndSetSemantics { }, contentAlignment = Alignment.CenterStart) {
                    Spacer(Modifier.fillMaxWidth().height(4.dp).background(Palette.N200, Corner.pill))
                    Pins.forEach { (_, at, _) -> Spacer(Modifier.offset(x = maxWidth * at - 7.dp).size(14.dp).background(Palette.SkyDeep, Corner.pill)) }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Pins.forEachIndexed { i, (at, _, text) ->
                    Column(Modifier.fillMaxWidth().background(if (i == 2) Palette.NoteSky else Palette.N100, Corner.field).press(Corner.field) { video.seek(at) }.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        NumberText(clock(at), style = Type.Sm.semibold)
                        Text(text, style = Type.Sm)
                    }
                }
                SampleTag()
            }
        }
    }
}
