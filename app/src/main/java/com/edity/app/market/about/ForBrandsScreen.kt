package com.edity.app.market.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.format.whole
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SampleTag
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.market.fees
import com.edity.app.market.order.tone
import com.edity.app.market.pct
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute

/** How hiring works here and what it costs, in one read: for someone who has not hired yet */
@Composable
fun ForBrandsScreen() {
    val nav = LocalNav.current
    AboutPage(
        "สำหรับแบรนด์", "จ้างครีเอเตอร์รีวิวสินค้าของคุณ", "เล่าว่าขายอะไร Edity ช่วยหาคนที่เหมาะ คุณตรวจร่างก่อนทุกครั้ง แล้วจ่ายเมื่องานเสร็จ", "ทำงานกันอย่างไร",
        listOf(
            "เล่างาน" to "บอกสินค้า จุดขาย และคำที่ห้ามใช้ ให้ AI ช่วยร่างบรีฟได้",
            "เลือกคน" to "ให้ AI ช่วยหา ค้นเอง หรือลงประกาศรอข้อเสนอ",
            "ตรวจร่าง" to "ปักความเห็นลงวินาทีที่อยากแก้ ก่อนคลิปจะขึ้นจริง",
            "งานจบ เงินจึงออก" to "เงินพักไว้ใน Safe Pay ครีเอเตอร์ได้รับเมื่อคุณยืนยัน ถ้าไม่ตอบภายใน ${fees().autoApproveHours.whole} ชม. ระบบยืนยันให้",
        ),
        sample = { CampaignSample() },
        bottom = {
            PillButton("หาครีเอเตอร์", { nav.open(EmployerRoute.Find) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            PillButton("ลงประกาศงานฟรี", { nav.open(MarketRoute.JobNew()) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) { c ->
        c.employerPlans.firstOrNull { it.id == "free" }?.let { free ->
            item(key = "single") {
                SkyCard {
                    Text("จ้างทีละงาน", style = Type.Base.medium)
                    Text("ค่าบริการ ${pct(free.buyerFeePct)}", style = Type.Xl2)
                    Text("บวกจากค่าจ้างที่ตกลงกัน ไม่มีค่ารายเดือน", color = Palette.N700)
                }
            }
        }
        // a plan is sold only where digital goods may be
        val plans = if (AppConfig.now.features.digitalSales) c.employerPlans.filter { it.id != "free" } else emptyList()
        if (c.ugcPacks.isNotEmpty() || plans.isNotEmpty()) item(key = "more") {
            EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 6.dp)) {
                c.ugcPacks.forEachIndexed { i, p ->
                    if (i > 0) Hairline()
                    PriceLink(p.name, baht(p.priceThb), "${p.includes.joinToString(", ")} รวมค่าบริการแล้ว") { nav.open(EmployerRoute.Packs) }
                }
                plans.forEachIndexed { i, p ->
                    if (i > 0 || c.ugcPacks.isNotEmpty()) Hairline()
                    PriceLink(p.name, baht(p.priceThb), p.features.joinToString(", "), per = "ต่อ 30 วัน") { nav.open(EmployerRoute.EmployerPlan) }
                }
            }
        }
    }
}

/** an example of a campaign, marked as one; the tones are the ones the real list uses */
@Composable
private fun CampaignSample() {
    EdityCard {
        CardHead("แคมเปญสบู่สมุนไพร") { SampleTag() }
        Text("สบู่สมุนไพร ผิวแพ้ง่าย รีวิวใช้จริง 7 วัน ห้ามพูดว่ารักษาสิว", Modifier.padding(top = 12.dp, bottom = 4.dp).fillMaxWidth().background(Palette.SkyTint, Corner.field).padding(horizontal = 16.dp, vertical = 12.dp), style = Type.Sm, color = Palette.SkyInk)
        listOf(
            Triple("ครีเอเตอร์ ก", "ส่งร่างแล้ว รอคุณตรวจ", TagTone.Sky),
            Triple("ครีเอเตอร์ ข", "ได้รับสินค้าแล้ว กำลังถ่าย", TagTone.Plain),
            Triple("ครีเอเตอร์ ค", "รอตอบรับคำชวน", TagTone.Plain),
            Triple("ครีเอเตอร์ ง", "โพสต์แล้ว งานจบ", TagTone.Good),
        ).forEachIndexed { i, (name, state, tone) ->
            if (i > 0) Hairline()
            FlowRow(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, Modifier.padding(end = 12.dp), style = Type.Base.medium)
                Tag(state, tone = tone)
            }
        }
    }
}
