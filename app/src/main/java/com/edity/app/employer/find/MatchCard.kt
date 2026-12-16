package com.edity.app.employer.find

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.number
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.MatchResult
import com.edity.app.design.Avatar
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.Glyph
import com.edity.app.design.LinkButton
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.Tag
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.tabular
import com.edity.app.employer.campaign.name
import com.edity.app.hub.planner.open
import com.edity.app.market.PersonName
import com.edity.app.market.Points
import com.edity.app.market.hire.SavedCreators
import com.edity.app.market.top
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.PlatformMarks
import com.edity.app.shared.RatingText
import java.util.Locale
import kotlin.math.roundToInt

/** things worth checking before hiring this person, read from the profile */
internal fun CreatorCard.checks(budget: Double?): List<String> = buildList {
    val top = platforms.top
    if (availability == "closed") add("ตอนนี้ปิดรับงานอยู่ ถามก่อนว่าเริ่มได้เมื่อไร")
    if (budget != null && budget > 0 && rateFrom > budget) add("ราคาเริ่มต้น ${baht(rateFrom)} สูงกว่างบที่ตั้งไว้")
    if (top != null && top.followers >= 5000 && top.avgViews > 0 && top.avgViews / top.followers < 0.03)
        add("ยอดดูเฉลี่ยราว ${String.format(Locale.US, "%.1f", top.avgViews / top.followers * 100)}% ของผู้ติดตาม ขอดูสถิติย้อนหลัง 28 วันก่อนตกลงราคา")
    if (top != null && top.url.isNullOrEmpty()) add("ยังไม่ได้ใส่ลิงก์ช่อง ขอลิงก์มาเปิดดูคลิปจริงก่อน")
    if (completedOrders == 0.0) add("ยังไม่เคยจบงานบน Edity ลองเริ่มจากงานเล็กหนึ่งคลิปก่อน")
}

/** one creator of the answer: how well they fit, why, and what to check before hiring */
@Composable
internal fun MatchCard(r: MatchResult, rank: Int, budget: Double?) {
    val nav = LocalNav.current
    val c = r.creator
    val score = r.score.roundToInt().coerceIn(0, 100)
    val checks = (listOfNotNull(r.caution?.ifEmpty { null }) + c.checks(budget)).take(3)
    val saved = SavedCreators.has(c)
    EdityCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberText("$rank", Modifier.widthIn(min = 22.dp).semantics { contentDescription = "อันดับ $rank" }, style = Type.Xl2)
            Avatar(c.name, c.avatar)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                PersonName(c.name, c.verified, c.demo)
                Text(c.tagline.ifEmpty { "@${c.handle}" }, style = Type.Sm, color = Palette.Ink2, maxLines = 2)
            }
        }
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Tag(c.score?.let { "คะแนนบน Edity ${it.toInt()}" } ?: "ใหม่บน Edity")
            if (c.completedOrders > 0) Tag("จบงานแล้ว ${number(c.completedOrders)} งาน")
            if (c.boosted == true) Tag("โปรโมต")
        }
        Column(Modifier.padding(top = 14.dp).clearAndSetSemantics { contentDescription = "เข้ากับบรีฟ $score จาก 100" }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NumberText("$score", Modifier.alignByBaseline(), style = Type.Xl2)
                Text("/ 100 เข้ากับบรีฟ", Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
            }
            ProgressBar(score / 100f)
        }
        if (r.reasons.isNotEmpty()) Points(r.reasons, Modifier.padding(top = 12.dp))
        if (checks.isNotEmpty()) Fill(Modifier.padding(top = 14.dp)) {
            Text("ควรเช็กก่อนจ้าง", Modifier.padding(bottom = 5.dp), style = Type.Sm.medium)
            Points(checks, small = true)
        }
        val top = c.platforms.top
        FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            if (top != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { PlatformMarks(listOf(top.platform), size = 16.dp); Text("ผู้ติดตาม ${count(top.followers)}", style = Type.Sm.tabular) }
                if (top.avgViews > 0) Text("ยอดดูเฉลี่ย ${count(top.avgViews)}", style = Type.Sm.tabular, color = Palette.Ink2)
            }
            Text(if (c.rateFrom > 0) "เริ่มต้น ${baht(c.rateFrom)}" else "ยังไม่ระบุราคา", style = Type.Sm.tabular)
            Labels.availability[c.availability]?.let { Text(it, style = Type.Sm, color = Palette.Ink2) }
            RatingText(c.rating, c.reviewCount)
        }
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("ดูโปรไฟล์", { nav.open(MarketRoute.CreatorDetail(c.handle)) }, kind = ButtonKind.Line)
            PillButton(if (saved) "เก็บไว้แล้ว" else "เก็บไว้ก่อน", { SavedCreators.toggle(c) }, Modifier.semantics { selected = saved }, kind = ButtonKind.Line, glyph = if (saved) Glyph.Check else Glyph.Plus)
        }
    }
}

private val Meanings = listOf(
    "เข้ากับบรีฟ" to "เทียบโปรไฟล์กับบรีฟของคุณ ไม่ได้บอกว่าใครเก่งกว่าใคร",
    "คะแนนบน Edity" to "เต็ม 100 คิดจากรีวิวของผู้จ้าง การส่งร่างทันกำหนด และจำนวนงานที่จบบน Edity",
    "ใหม่บน Edity" to "ยังไม่มีรีวิวหรือจบงานไม่ถึง 3 งาน จึงยังไม่มีคะแนน ไม่ได้แปลว่าทำงานไม่ดี",
    "โปรโมต" to "ครีเอเตอร์จ่ายเพื่อให้โปรไฟล์ขึ้นก่อน ไม่มีผลกับคะแนน",
    "ผู้ติดตามและยอดดู" to "ครีเอเตอร์กรอกเอง เปิดช่องจริงดูก่อนจ้างทุกครั้ง",
)

/** what the marks beside a creator mean; closed until someone wants to know */
@Composable
internal fun MatchMeanings() {
    var open by rememberSaveable { mutableStateOf(false) }
    LinkButton("ป้ายและตัวเลขเหล่านี้หมายถึงอะไร", { open = true }, Modifier.offset(x = (-8).dp))
    BottomSheet(open, { open = false }, "ป้ายและตัวเลขเหล่านี้หมายถึงอะไร") {
        Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Meanings.forEach { (name, text) -> Column { Text(name, style = Type.Base.medium); Text(text, style = Type.Sm, color = Palette.Ink2) } }
        }
    }
}
