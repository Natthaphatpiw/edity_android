package com.edity.app.employer

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.edity.app.core.generated.Campaign
import com.edity.app.core.net.Api
import com.edity.app.core.state.Ask
import com.edity.app.core.state.Rows
import com.edity.app.core.state.pages
import com.edity.app.core.upload.text
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.moreRows
import com.edity.app.employer.campaign.CampaignRow
import com.edity.app.employer.campaign.ended
import com.edity.app.hub.planner.open
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import kotlinx.serialization.Serializable

@Serializable
private class CampaignPage(val items: List<Campaign> = emptyList(), val total: Double = 0.0, val nextCursor: String? = null, val running: Double = 0.0)

/** The employer's campaigns, running ones first, and how many are running. [open]: only those that can still take people */
internal suspend fun campaignsPage(ask: Ask, open: Boolean = false): Rows<Campaign, Int> =
    Api.get<CampaignPage>("/v1/employer/campaigns", "open" to if (open) 1 else null, *ask.query).let { Rows(it.items, it.total.toInt(), it.nextCursor, it.running.toInt()) }

/** the employer's campaigns: the ones running first, the finished ones below */
@Composable
fun CampaignsScreen() {
    val nav = LocalNav.current
    val list = pages("campaigns", key = Campaign::id, on = "campaigns") { campaignsPage(it) }
    Page(
        "แคมเปญ", onRefresh = { list.refresh() },
        actions = { RoundIconButton("สร้างแคมเปญ", { nav.open(EmployerRoute.CampaignNew()) }, glyph = Glyph.Plus, ink = true) },
    ) {
        loaded(list, { EdityCard { SkeletonRows(5) } }) { p ->
            if (p.items.isEmpty()) item("empty") {
                EdityCard { EmptyState("ยังไม่มีแคมเปญ", text = "เหมาะกับงานที่ใช้ครีเอเตอร์ตั้งแต่ 2 คนขึ้นไป ถ้าจ้างคนเดียว ลงประกาศงานหรือจ้างจากหน้าโปรไฟล์จะเร็วกว่า", icon = DuoIcon.Megaphone, action = "สร้างแคมเปญแรก", onAction = { nav.open(EmployerRoute.CampaignNew()) }) }
            } else {
                item("head") { Text("เขียนบรีฟครั้งเดียว จ้างครีเอเตอร์หลายคน แล้วตามสถานะทุกคนในหน้าเดียว", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700) }
                val (done, going) = p.items.partition { it.ended }
                listOf(Triple("กำลังเดินอยู่", going, p.extra), Triple("จบแล้ว", done, p.total - p.extra)).forEach { (title, items, n) ->
                    if (items.isNotEmpty()) item(title) {
                        EdityCard {
                            CardHead("$title $n")
                            items.forEachIndexed { i, c -> key(c.id) { if (i > 0) Hairline(); CampaignRow(c) } }
                        }
                    }
                }
                moreRows(list)
            }
        }
    }
}
