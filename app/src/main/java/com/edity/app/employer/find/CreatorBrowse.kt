package com.edity.app.employer.find

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.core.upload.text
import com.edity.app.design.Chip
import com.edity.app.design.ChipRow
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.LinkButton
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SearchField
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.cards
import com.edity.app.design.loaded
import com.edity.app.design.moreRows
import com.edity.app.design.semibold
import com.edity.app.design.whole
import com.edity.app.employer.campaign.name
import com.edity.app.hub.planner.open
import com.edity.app.market.ShortCategories
import com.edity.app.market.hire.CreatorTile
import com.edity.app.market.work.CardSkeletons
import com.edity.app.market.work.HireBoard
import com.edity.app.market.work.HireFilter
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import com.edity.app.shared.PickPill

private class ActiveFilter(val name: String, val without: HireFilter)

/** what narrows the list now; every part can be taken off on its own */
private fun HireFilter.active(): List<ActiveFilter> {
    fun step(steps: List<Pair<Int, String>>, v: Int) = steps.firstOrNull { it.first == v }?.second.orEmpty()
    return buildList {
        if (platform.isNotEmpty()) add(ActiveFilter(Labels.platforms[platform].orEmpty(), copy(platform = "")))
        if (style.isNotEmpty()) add(ActiveFilter(Labels.contentStyles[style].orEmpty(), copy(style = "")))
        if (deal.isNotEmpty()) add(ActiveFilter(Labels.dealTypes[deal].orEmpty(), copy(deal = "")))
        if (minFollowers > 0) add(ActiveFilter("ผู้ติดตาม ${step(HireFilter.followers(true), minFollowers)}", copy(minFollowers = 0)))
        if (maxPrice > 0) add(ActiveFilter("ราคาเริ่มต้น${step(HireFilter.prices(true), maxPrice)}", copy(maxPrice = 0)))
        if (open) add(ActiveFilter("รับงานอยู่เท่านั้น", copy(open = false)))
        if (verified) add(ActiveFilter("ยืนยันตัวตนแล้ว", copy(verified = false)))
    }
}

/** the directory, for an employer who wants to look for themselves */
internal fun LazyListScope.creatorBrowse(board: HireBoard, across: Int, nav: Nav, onFilter: () -> Unit) {
    item("search") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchField(board.q, { board.q = it }, Modifier.weight(1f), placeholder = "ชื่อ แนะนำตัว หรือจังหวัด")
            RoundIconButton("ตัวกรอง", onFilter, icon = DuoIcon.Filter, size = 52.dp, badge = board.filter.active().size)
        }
    }
    whole.item("categories") { ChipRow(listOf("" to "ทุกหมวด") + ShortCategories, board.filter.category, { board.filter = board.filter.copy(category = if (it == board.filter.category) "" else it) }) }
    val active = board.filter.active()
    if (active.isNotEmpty()) whole.item("active") {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            active.forEach { a -> Chip(a.name, false, { board.filter = a.without }, Modifier.semantics { contentDescription = "เอาตัวกรอง ${a.name} ออก" }, glyph = Glyph.Close) }
            if (active.size > 1) LinkButton("ล้างตัวกรอง", { board.filter = board.filter.cleared() })
        }
    }
    whole.loaded(board.list, { CardSkeletons(200.dp, across = across) }) { found ->
        val people = found.items.mapNotNull { it.creator }
        if (people.isEmpty()) this@creatorBrowse.item("nobody") {
            val narrowed = board.filter.count(true) > 0 || board.q.isNotBlank()
            EdityCard {
                if (narrowed) EmptyState("ไม่มีครีเอเตอร์ที่ตรงกับตัวกรองนี้", text = "ลองเอาตัวกรองออกบางข้อ หรือเล่างานให้ AI ช่วยหา", icon = DuoIcon.Search, action = "ล้างตัวกรอง", onAction = { board.filter = board.filter.cleared(); board.q = "" })
                else EmptyState("ยังไม่มีครีเอเตอร์ที่เปิดโปรไฟล์", text = "ครีเอเตอร์กำลังทยอยเปิดโปรไฟล์ ระหว่างนี้ลงประกาศงานไว้ได้ คนที่สนใจจะยื่นข้อเสนอเข้ามาเอง", icon = DuoIcon.Users, action = "ลงประกาศงาน", onAction = { nav.open(MarketRoute.JobNew()) })
            }
        } else {
            item("found") {
                Column(Modifier.padding(horizontal = Space.text)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("พบ ${found.total} คน", Modifier.weight(1f), style = Type.Lg.semibold)
                        PickPill("เรียงตาม", HireFilter.sorts(true), board.filter.sort, { board.filter = board.filter.copy(sort = it) })
                    }
                    Text("ผู้ติดตามและยอดดูเป็นตัวเลขที่ครีเอเตอร์กรอกเอง" + if (board.filter.maxPrice > 0) " ตัวกรองราคาไม่รวมคนที่ยังไม่ระบุราคา" else "", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.N700)
                }
            }
            this@creatorBrowse.cards(people, across, key = { it.id }, contentType = { "creator" }) { c, m -> CreatorTile(c, m) { nav.open(MarketRoute.CreatorDetail(c.handle)) } }
            moreRows(board.list)
        }
    }
}
