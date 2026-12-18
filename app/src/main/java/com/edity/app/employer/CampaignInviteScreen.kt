package com.edity.app.employer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.Rows
import com.edity.app.core.state.action
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.core.state.resource
import com.edity.app.core.state.rows
import com.edity.app.core.upload.text
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipRow
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.HowMany
import com.edity.app.design.Loaded
import com.edity.app.design.MoreRows
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SearchField
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Tick
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.employer.campaign.CampaignDetail
import com.edity.app.employer.campaign.name
import com.edity.app.employer.find.InvitedAnswer
import com.edity.app.employer.find.MatchStore
import com.edity.app.market.PersonName
import com.edity.app.market.top
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.Facts
import com.edity.app.shared.PickPill
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.jsonSaver
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** the server takes this many in one go */
private const val Most = 50

private enum class From { Search, Saved, Match }

/** picks several creators (search, the saved list, or the last answer of the AI) and invites them together */
@Composable
fun CampaignInviteScreen(route: EmployerRoute.CampaignInvite) {
    val nav = LocalNav.current
    val one = resource("campaign", route.id) { Api.get<CampaignDetail>("/v1/employer/campaigns/${route.id}") }
    val matched = MatchStore.last?.answer?.results.orEmpty().map { it.creator }
    var from by rememberSaveable { mutableStateOf(From.Search) }
    var words by rememberSaveable { mutableStateOf("") }
    // until somebody picks another one the campaign's own category is looked through
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    var picked by rememberSaveable(stateSaver = jsonSaver<List<CreatorCard>>()) { mutableStateOf(emptyList()) }
    var note by rememberSaveable { mutableStateOf("") }
    val send = action("invite")
    val leave = askBeforeLeaving((picked.isNotEmpty() || note.isNotBlank()) && !send.busy, "ยังไม่ได้ชวนคนที่เลือกไว้", "ออกโดยไม่ชวน", "เลือกต่อ")
    val campaign = one.data?.campaign
    val category = chosen ?: campaign?.category.orEmpty()
    var asked by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(words) { if (words.trim() != asked) { delay(350); asked = words.trim() } }
    val people = if (campaign == null) null else pages("people", from, if (from == From.Search) asked else "", if (from == From.Search) category else "", key = CreatorCard::id) {
        when (from) {
            From.Match -> Rows(matched, matched.size, null, Unit)
            From.Saved -> Api.get<Paged<CreatorCard>>("/v1/employer/saved").rows
            From.Search -> page<CreatorCard>(it, "/v1/market/creators", "open" to 1, "q" to asked.ifEmpty { null }, "category" to category.ifEmpty { null })
        }
    }
    val there = one.data?.members.orEmpty().map { it.creatorId }.toSet()

    Page(
        "ชวนครีเอเตอร์", onBack = leave, onRefresh = { coroutineScope { launch { one.refresh() }; people?.refresh() } },
        bottom = if (campaign == null) null else ({
            CallError(send.error?.takeIf { !it.needsPlan })
            PillButton(if (send.busy) "กำลังชวน" else if (picked.isEmpty()) "ชวน" else "ชวน ${picked.size} คน", {
                send.run {
                    val n = Api.post<InvitedAnswer>("/v1/employer/campaigns/${route.id}/invite", json("creatorIds" to picked.map { it.id }, "note" to note.trim())).invited.toInt()
                    val missed = picked.size - n
                    Toasts.show("ชวนแล้ว $n คน" + if (missed > 0) " อีก $missed คนชวนไม่ได้ เพราะอยู่ในแคมเปญแล้วหรือปิดโปรไฟล์ไป" else "")
                    Changes.tell("campaigns")
                    nav.back()
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = picked.isNotEmpty(), busy = send.busy)
        }),
    ) {
        loaded(one, { EdityCard { SkeletonRows(5) } }) {
            item("head") { Text("เลือกได้หลายคนแล้วชวนพร้อมกัน ยังไม่เสียเงินจนกว่าจะกดจ้าง", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700) }
            item("note") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextArea(note, { note = it }, label = "ข้อความถึงครีเอเตอร์ (ไม่บังคับ)", placeholder = "เช่น ชอบคลิปรีวิวครัวของคุณมาก", help = "ส่งไปพร้อมบรีฟและค่าจ้างของแคมเปญ", minLines = 2, maxLines = 5, maxLength = 300)
                    if (picked.any { it.demo }) Text("ครีเอเตอร์ตัวอย่างตอบรับทันที มีไว้ให้ซ้อมใช้ระบบ ไม่มีเงินจริง", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.Ink2)
                }
            }
            item("from") { ChipRow(listOfNotNull(From.Search to "ค้นหา", From.Saved to "ที่เก็บไว้", if (matched.isEmpty()) null else From.Match to "ผล AI Match ล่าสุด"), from, { from = it }) }
            if (from == From.Search) item("search") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SearchField(words, { words = it }, placeholder = "ชื่อ หรือสิ่งที่ทำ เช่น สกินแคร์")
                    PickPill("หมวด", listOf("" to "ทุกหมวด") + Labels.marketCategories.toList(), category, { chosen = it })
                }
            }
            item("people") {
                EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                    if (people != null) Loaded(people, skeleton = { SkeletonRows(5) }) { (list) ->
                        if (list.isEmpty()) EmptyState(if (from == From.Saved) "ยังไม่ได้เก็บใครไว้" else "ไม่พบครีเอเตอร์ที่รับงานอยู่ตามที่ค้น", text = if (from == From.Saved) null else "ลองเปลี่ยนคำหรือเลือกทุกหมวด", icon = if (from == From.Saved) DuoIcon.Star else DuoIcon.Search)
                        Column {
                            HowMany(people.total, "คน", Modifier.padding(top = 10.dp, bottom = 2.dp))
                            list.forEachIndexed { i, c ->
                                key(c.id) {
                                    if (i > 0) Hairline()
                                    val on = picked.any { it.id == c.id }
                                    InviteRow(c, on, inside = c.id in there, enabled = on || picked.size < Most) { picked = if (on) picked.filter { it.id != c.id } else picked + c }
                                }
                            }
                            MoreRows(people)
                        }
                    }
                }
            }
        }
    }
    PlanLimit(send.error) { send.error = null }
}

@Composable
private fun InviteRow(c: CreatorCard, on: Boolean, inside: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val top = c.platforms.top
    Row(
        Modifier.fillMaxWidth().alpha(if (inside) 0.6f else 1f).toggleable(on, enabled = enabled && !inside, role = Role.Checkbox) { onToggle() }.heightIn(min = 60.dp).padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Tick(done = on || inside)
        Avatar(c.name, c.avatar, size = 42.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PersonName(c.name, c.verified, c.demo)
            if (inside) Text("อยู่ในแคมเปญนี้แล้ว", style = Type.Sm, color = Palette.Ink2)
            else {
                Facts(top?.let { "ผู้ติดตาม ${count(it.followers)}" }, c.score?.let { "คะแนนบน Edity ${it.toInt()}" }, if (c.boosted == true) "โปรโมต" else null, if (c.rateFrom > 0) "เริ่ม ${baht(c.rateFrom)}" else null)
                if (c.tagline.isNotEmpty()) Text(c.tagline, style = Type.Sm, color = Palette.Ink2, maxLines = 2)
            }
        }
    }
}
