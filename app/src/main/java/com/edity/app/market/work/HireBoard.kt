package com.edity.app.market.work

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.page
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Chip
import com.edity.app.design.ChipFlow
import com.edity.app.design.ChipRow
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Labelled
import com.edity.app.design.ListRow
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.cards
import com.edity.app.design.loaded
import com.edity.app.design.moreRows
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.design.whole
import com.edity.app.market.SafePayNote
import com.edity.app.market.ShortCategories
import com.edity.app.market.hire.CreatorTile
import com.edity.app.market.hire.ServiceTile
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import kotlinx.coroutines.CoroutineScope

/** What an employer is looking for, and the answer: packages with a price, or people */
@Stable
internal class HireBoard(scope: CoroutineScope, category: String) {
    var people by mutableStateOf(false)
        private set
    var q by mutableStateOf("")
    var filter by mutableStateOf(HireFilter(category = category))
    /** a row of the side that is open: a package, or a person */
    class Found(val service: ServiceCard? = null, val creator: CreatorCard? = null) {
        val id get() = service?.id ?: creator?.id.orEmpty()
    }

    val list: PagedList<Found, Unit> = PagedList(scope, Found::id) { ask ->
        val query = arrayOf("q" to q.trim().ifEmpty { null }, *filter.query(people))
        if (people) page<CreatorCard>(ask, "/v1/market/creators", *query).map { Found(creator = it) } else page<ServiceCard>(ask, "/v1/market/services", *query).map { Found(service = it) }
    }

    fun question() = listOf(q.trim(), filter, people)

    /** each side has its own ways to sort, sizes and prices */
    fun show(side: Boolean) {
        if (side == people) return
        filter = filter.copy(sort = "recommended", minFollowers = 0, maxPrice = 0)
        list.clear()
        people = side
    }
}

internal data class HireFilter(
    val category: String = "", val platform: String = "", val sort: String = "recommended", val style: String = "", val deal: String = "",
    val minFollowers: Int = 0, val maxPrice: Int = 0, val verified: Boolean = false, val open: Boolean = false,
) {
    fun count(people: Boolean) = listOf(
        category.isNotEmpty(), platform.isNotEmpty(), minFollowers > 0, maxPrice > 0, verified, people && style.isNotEmpty(), people && deal.isNotEmpty(), people && open,
    ).count { it }

    fun cleared() = HireFilter(sort = sort)

    fun query(people: Boolean): Array<Pair<String, Any?>> = arrayOf(
        "sort" to sort, "category" to category.ifEmpty { null }, "platform" to platform.ifEmpty { null },
        "minFollowers" to minFollowers.takeIf { it > 0 }, "maxPrice" to maxPrice.takeIf { it > 0 }, "verified" to if (verified) 1 else null,
        "style" to style.takeIf { people && it.isNotEmpty() }, "deal" to deal.takeIf { people && it.isNotEmpty() }, "open" to if (people && open) 1 else null,
    )

    companion object {
        fun sorts(people: Boolean) =
            if (people) listOf("recommended" to "แนะนำ", "followers" to "ผู้ติดตามมากสุด", "rating" to "คะแนนรีวิวสูงสุด", "price_asc" to "ราคาเริ่มต้นต่ำสุด", "new" to "เปิดโปรไฟล์ล่าสุด")
            else listOf("recommended" to "แนะนำ", "rating" to "คะแนนสูงสุด", "orders" to "จ้างบ่อยสุด", "price_asc" to "ราคาต่ำไปสูง", "price_desc" to "ราคาสูงไปต่ำ")
        fun followers(people: Boolean) =
            listOf(0 to "ทุกขนาด") + (if (people) listOf(1_000 to "1 พันขึ้นไป") else emptyList()) + listOf(10_000 to "1 หมื่นขึ้นไป", 50_000 to "5 หมื่นขึ้นไป", 100_000 to "1 แสนขึ้นไป")
        fun prices(people: Boolean) =
            listOf(0 to "ทุกงบ") + (if (people) listOf(1_000, 3_000, 5_000, 10_000) else listOf(1_500, 3_000, 6_000)).map { it to "ไม่เกิน ${baht(it.toDouble())}" }
    }
}

/** the directory for whoever hires: packages or people, with the filters of /hire */
internal fun LazyListScope.hireSide(board: HireBoard, across: Int, nav: Nav, onFilter: () -> Unit) {
    whole.item(key = "hire-categories") {
        ChipRow(listOf("" to "ทุกหมวด") + ShortCategories, board.filter.category, { board.filter = board.filter.copy(category = if (it == board.filter.category) "" else it) })
    }
    whole.item(key = "hire-what") { HireHead(board, onFilter) }
    whole.loaded(board.list, skeleton = { CardSkeletons(200.dp, across = across) }) { found ->
        if (found.total == 0) this@hireSide.item(key = "nobody") { Nobody(board) { nav.open(MarketRoute.JobNew()) } }
        this@hireSide.cards(found.items, across, key = { it.id }, contentType = { if (it.service != null) "service" else "creator" }) { row, m ->
            row.service?.let { ServiceTile(it, m) { nav.open(MarketRoute.ServiceDetail(it.id)) } }
            row.creator?.let { CreatorTile(it, m) { nav.open(MarketRoute.CreatorDetail(it.handle.ifEmpty { it.id })) } }
        }
        moreRows(board.list)
    }
    item(key = "find") {
        EdityCard(padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), onClick = { nav.open(EmployerRoute.Find) }) {
            ListRow("ให้ AI ช่วยหาคนที่เหมาะ", sub = "เล่าว่าขายอะไร แล้วเลือกจากคนที่ตรงกับงาน", icon = DuoIcon.Target, chevron = true)
        }
    }
    item(key = "safe-pay") { SafePayNote() }
}

@Composable
private fun HireHead(board: HireBoard, onFilter: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(false to "แพ็กเกจ", true to "ครีเอเตอร์").forEach { (side, name) ->
            val on = board.people == side
            Row(
                Modifier.press(Corner.pill, role = Role.Tab) { board.show(side) }.semantics { selected = on }.heightIn(min = 48.dp).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, style = Type.Xl.semibold, color = if (on) Palette.Ink else Palette.Muted)
                board.list.data?.takeIf { on }?.let { NumberText("${it.total}", style = Type.Sm, color = Palette.Ink2) }
            }
        }
        Spacer(Modifier.weight(1f))
        val n = board.filter.count(board.people)
        if (LocalDensity.current.fontScale > 1.15f) RoundIconButton("ตัวกรอง", onFilter, glyph = Glyph.Filter, ink = n > 0)
        else Chip(if (n > 0) "ตัวกรอง $n" else "ตัวกรอง", n > 0, onFilter, glyph = Glyph.Filter)
    }
}

@Composable
private fun Nobody(board: HireBoard, onPost: () -> Unit) {
    val filtered = board.filter.count(board.people) > 0
    EdityCard {
        EmptyState(
            "ยังไม่มีครีเอเตอร์ตรงเงื่อนไขนี้", text = "ลองลดตัวกรอง หรือลงประกาศให้ครีเอเตอร์มายื่นข้อเสนอเอง", icon = DuoIcon.Search,
            action = if (filtered) "ล้างตัวกรอง" else "ลงประกาศงาน", onAction = { if (filtered) board.filter = board.filter.cleared() else onPost() },
        )
    }
}

@Composable
internal fun HireFilterSheet(open: Boolean, onClose: () -> Unit, board: HireBoard) {
    val f = board.filter
    val people = board.people
    @Composable fun <K> Group(title: String, options: List<Pair<K, String>>, value: K, pick: (K) -> Unit) =
        Labelled(title) { ChipFlow(options, { it == value }, pick) }
    BottomSheet(
        open, onClose, "ตัวกรอง",
        bottom = {
            val total = board.list.data?.takeIf { !board.list.loading }?.total
            PillButton(if (total == null) "ดูรายการ" else "ดู $total ${if (people) "คน" else "บริการ"}", onClose, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            if (f.count(people) > 0) PillButton("ล้างตัวกรอง", { board.filter = f.cleared() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Group("เรียงตาม", HireFilter.sorts(people), f.sort) { board.filter = f.copy(sort = it) }
            Group("ช่องทาง", listOf("" to "ทุกช่องทาง") + Labels.platforms.toList(), f.platform) { board.filter = f.copy(platform = it) }
            Group("ผู้ติดตาม", HireFilter.followers(people), f.minFollowers) { board.filter = f.copy(minFollowers = it) }
            Group(if (people) "ราคาเริ่มต้น" else "งบต่อชิ้นงาน", HireFilter.prices(people), f.maxPrice) { board.filter = f.copy(maxPrice = it) }
            if (people) {
                Group("สไตล์คลิป", listOf("" to "ทุกสไตล์") + Labels.contentStyles.toList(), f.style) { board.filter = f.copy(style = it) }
                Group("รับงานแบบ", listOf("" to "ทุกแบบ") + Labels.dealTypes.toList(), f.deal) { board.filter = f.copy(deal = it) }
                SwitchRow("เฉพาะคนที่รับงานอยู่", f.open, { board.filter = f.copy(open = it) })
            }
            SwitchRow("ยืนยันตัวตนแล้วเท่านั้น", f.verified, { board.filter = f.copy(verified = it) })
        }
    }
}
