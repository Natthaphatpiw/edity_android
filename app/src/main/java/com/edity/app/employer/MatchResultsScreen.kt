package com.edity.app.employer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.number
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.employer.find.InviteMany
import com.edity.app.employer.find.MatchCard
import com.edity.app.employer.find.MatchMeanings
import com.edity.app.employer.find.MatchStore
import com.edity.app.hub.planner.open
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute

/** the answer to a brief: up to five creators, why each one fits, and what to check before hiring */
@Composable
fun MatchResultsScreen() {
    val nav = LocalNav.current
    var inviting by rememberSaveable { mutableStateOf(false) }
    val k = MatchStore.last
    // the kept answer can be older than a star pressed on the website
    val stars = resource("stars", on = "saved") { Api.get<Paged<CreatorCard>>("/v1/employer/saved").items.map { it.id }.toSet() }.data
    val people = k?.answer?.results.orEmpty()
    fun editBrief() = if (nav.behind?.route == EmployerRoute.Find) { nav.back(); Unit } else nav.replace(EmployerRoute.Find)
    Page(
        "ผลการหาจากบรีฟ",
        actions = if (k == null) null else ({ RoundIconButton("ล้างผลนี้", { nav.back(); MatchStore.clear() }, glyph = Glyph.Trash) }),
        bottom = if (people.isEmpty()) null else ({ PillButton("ชวนหลายคนพร้อมกัน", { inviting = true }, Modifier.fillMaxWidth(), size = ButtonSize.Large) }),
    ) {
        when {
            k == null -> item("none") { EdityCard { EmptyState("ยังไม่มีผลจากบรีฟ", text = "เล่างานให้ AI ช่วยเลือกคนที่เข้ากับสินค้า", icon = DuoIcon.Search, action = "ให้ AI ช่วยหา", onAction = ::editBrief) } }
            people.isEmpty() -> item("nobody") {
                EdityCard {
                    if (k.answer.considered == 0.0) EmptyState("ยังไม่มีครีเอเตอร์ที่เปิดโปรไฟล์ให้เทียบ", text = "ครีเอเตอร์กำลังทยอยเปิดโปรไฟล์ ระหว่างนี้ลงประกาศงานไว้ได้ คนที่สนใจจะยื่นข้อเสนอเข้ามาเอง ครั้งนี้ไม่ได้ใช้เครดิต", icon = DuoIcon.Users, action = "ลงประกาศงาน", onAction = { nav.open(MarketRoute.JobNew()) })
                    else EmptyState("ไม่พบคนที่เข้ากับบรีฟนี้", text = "เทียบจากครีเอเตอร์ ${number(k.answer.considered)} คนแล้วยังไม่มีใครตรง ลองเล่าบรีฟให้กว้างขึ้น เอาเงื่อนไขออกบางข้อ หรือเลือกดูเองจากรายชื่อ", icon = DuoIcon.Search, action = "แก้บรีฟ", onAction = ::editBrief)
                }
            }
            else -> {
                item("head") {
                    Column(Modifier.padding(horizontal = Space.text), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Heading("ครีเอเตอร์ที่เข้ากับบรีฟนี้ ${people.size} คน", style = Type.Xl2)
                        k.answer.summary?.ifEmpty { null }?.let { Text("Edity เข้าใจว่า ${it.replace(Regex("^Edity\\s*เข้าใจว่า\\s*"), "")}", color = Palette.N700) }
                        Text("เทียบจากครีเอเตอร์ที่เปิดโปรไฟล์อยู่ ${number(k.answer.considered)} คน คะแนนบอกว่าเข้ากับบรีฟนี้แค่ไหน ไม่ได้บอกว่าใครเก่งกว่า", style = Type.Sm, color = Palette.N700)
                    }
                }
                if (k.answer.by == "rules") item("rules") { NotRead(k) }
                itemsIndexed(people, key = { _, r -> r.creator.id }) { i, r -> MatchCard(r.copy(creator = r.creator.copy(saved = stars?.contains(r.creator.id) ?: r.creator.saved)), i + 1, k.request.budgetMax) }
                item("foot") {
                    Column(Modifier.padding(horizontal = Space.text)) {
                        MatchMeanings()
                        Text("ยังไม่ใช่คนที่มองหา แก้บรีฟแล้วหาอีกครั้ง หรือเลือกดูเองจากรายชื่อ", style = Type.Sm, color = Palette.Ink2)
                        LinkButton("แก้บรีฟ", ::editBrief, Modifier.offset(x = (-8).dp))
                    }
                }
            }
        }
    }
    InviteMany(inviting, { inviting = false }, people.map { it.creator })
}

/** the AI did not read the brief: why, and what to do about it */
@Composable
private fun NotRead(k: MatchStore.Kept) {
    val nav = LocalNav.current
    val order = "อันดับนี้จึงเรียงจากข้อมูลในโปรไฟล์เท่านั้น คือหมวด ช่องทาง ผู้ติดตาม และราคา"
    val why = when (k.answer.fallback) {
        "credits" -> "เครดิตไม่พอให้ AI อ่านบรีฟ $order เติมเครดิตแล้วกดหาอีกครั้งเพื่อให้ AI อ่านบรีฟ"
        "unavailable" -> "ตอนนี้ AI ใช้ไม่ได้ $order ลองกดหาอีกครั้งในอีกสักครู่"
        else -> "อันดับนี้เรียงจากข้อมูลในโปรไฟล์เท่านั้น คือหมวด ช่องทาง ผู้ติดตาม และราคา AI ไม่ได้อ่านบรีฟ"
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Notice(why + if (k.request.category == null) " ถ้าอยากได้อันดับที่ตรงขึ้นตอนนี้ เลือกหมวดสินค้าใน “ตั้งเงื่อนไขเพิ่ม” แล้วกดหาอีกครั้ง" else "", tone = NoticeTone.Warn)
        if (k.answer.fallback == "credits") LinkButton("ดูเครดิตและวิธีเติม", { nav.open(AccountRoute.Credits) })
    }
}
