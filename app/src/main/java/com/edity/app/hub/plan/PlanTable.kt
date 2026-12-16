package com.edity.app.hub.plan

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.fileSize
import com.edity.app.core.generated.PlanInfo
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.employer.campaign.name
import com.edity.app.market.pct

private const val Yes = "มี"
private const val No = "ไม่มี"

private class PlanLine(val name: String, val free: String, val pro: String)

/** what differs, worked out from the plan table; a row that is the same on both sides is left out */
private fun lines(free: PlanInfo, pro: PlanInfo): List<PlanLine> {
    fun both(name: String, of: (PlanInfo) -> String) = PlanLine(name, of(free), of(pro))
    fun monthly(n: Double?, unit: String) = if (n == null) "ไม่ระบุ" else if (n < 0) "ไม่จำกัด" else "${n.toInt()} ${unit}ต่อเดือน"
    return listOf(
        both("ค่าบริการเมื่อมีคนจ้างผ่าน Edity") { pct(it.creatorFeePct ?: 0.0) },
        both("เครดิต AI ทุกเดือน") { if (it.monthlyCredits > 0) "${it.monthlyCredits.toInt()} เครดิต" else No },
        both("ส่วนลดเมื่อใช้ AI โหมดโปร") { p -> p.proAiDiscountPct?.takeIf { it > 0 }?.let(::pct) ?: No },
        both("คิดสคริปต์และเช็กคำเสี่ยง") { monthly(it.scriptsPerMonth, "ครั้ง") },
        both("ลิงก์ให้ลูกค้าตรวจร่าง") { monthly(it.reviewLinksPerMonth, "ลิงก์") },
        both("คลังวิดีโอ") { p -> fileSize(p.storageBytes) + (p.maxVideos?.takeIf { it > 0 }?.let { " หรือ ${it.toInt()} คลิป" } ?: "") },
        both("สไตล์ตัดต่อที่จำไว้") { "${(it.styleLimit ?: 0.0).toInt()} สไตล์" },
        PlanLine("เทมเพลตพรีเมียม", "ปลดล็อกทีละชิ้นด้วยเครดิต", "ใช้ได้ทุกชิ้น"),
        PlanLine("ใบเสนอราคา ใบแจ้งหนี้ ใบเสร็จ และไฟล์สรุปปีภาษี", No, Yes),
        PlanLine("เก็บใบ 50 ทวิ แยกตามปี", No, Yes),
        PlanLine("มีเดียคิท: เห็นชื่อร้านที่เข้ามาและคลิปที่ถูกกด", No, Yes),
        PlanLine("หน้ามีเดียคิทและหน้าตรวจร่างไม่มีชื่อ Edity", No, Yes),
    ).filter { it.free != it.pro }
}

@Composable
internal fun PlanTable(free: PlanInfo, pro: PlanInfo) = EdityCard {
    CardHead("ฟรีกับ Pro ต่างกันตรงไหน")
    val lines = remember(free, pro) { lines(free, pro) }
    // three columns have no room for large letters
    if (LocalDensity.current.fontScale > 1.35f) lines.forEachIndexed { i, l ->
        if (i > 0) Hairline()
        Column(Modifier.padding(vertical = 10.dp).semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(l.name, style = Type.Base.medium)
            Text("ฟรี ${l.free}", color = Palette.Ink2)
            Text("Pro ${l.pro}", style = Type.Base.medium)
        }
    } else Column(Modifier.padding(top = 12.dp).clip(Corner.tile)) {
        Row(Modifier.height(IntrinsicSize.Min).clearAndSetSemantics { }) {
            Spacer(Modifier.weight(1f))
            PlanCell("ฟรี", false, Type.Row.medium)
            PlanCell("Pro", true, Type.Row.semibold)
        }
        lines.forEach { l ->
            Hairline()
            Row(Modifier.height(IntrinsicSize.Min).clearAndSetSemantics { contentDescription = "${l.name} ฟรี ${l.free} Pro ${l.pro}" }, verticalAlignment = Alignment.CenterVertically) {
                Text(l.name, Modifier.weight(1f).padding(vertical = 11.dp).padding(end = 8.dp), style = Type.Sm)
                PlanCell(l.free, false, Type.Sm, if (l.free == No) Palette.Muted else Palette.Ink2)
                PlanCell(l.pro, true, Type.Sm.medium)
            }
        }
    }
}

@Composable
private fun PlanCell(text: String, pro: Boolean, style: TextStyle, color: Color = Palette.Ink) {
    Box(Modifier.width(if (pro) 94.dp else 86.dp).fillMaxHeight().background(if (pro) Palette.NoteSky else Color.Transparent).padding(horizontal = 6.dp, vertical = 11.dp), contentAlignment = Alignment.Center) {
        if (text == Yes) Icon(Glyph.Check, size = 18.dp, tint = Palette.Good, weight = 2.6f) else Text(text, style = style.tabular, color = color, align = TextAlign.Center)
    }
}
