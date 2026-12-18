package com.edity.app.market.work

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.whole
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.core.session.Session
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.page
import com.edity.app.design.Avatar
import com.edity.app.design.BottomSheet
import com.edity.app.design.Chip
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.HowMany
import com.edity.app.design.ListRow
import com.edity.app.design.LocalSide
import com.edity.app.design.Palette
import com.edity.app.design.Skeleton
import com.edity.app.design.Space
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.bleed
import com.edity.app.design.loaded
import com.edity.app.design.moreRows
import com.edity.app.market.ShortCategories
import com.edity.app.market.isOpen
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import com.edity.app.shared.PickSheet
import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.Serializable

/** Job posts with the filters of the website */
@Stable
internal class JobBoard(scope: CoroutineScope) {
    var q by mutableStateOf("")
    var platform by mutableStateOf("")
    var category by mutableStateOf("")
    val filtered get() = q.isNotBlank() || platform.isNotEmpty() || category.isNotEmpty()
    val list = PagedList(scope, JobPost::id) { ask ->
        page<JobPost>(ask, "/v1/market/jobs", "q" to q.trim().ifEmpty { null }, "platform" to platform.ifEmpty { null }, "category" to category.ifEmpty { null })
    }

    fun question() = listOf(q.trim(), platform, category)
    fun clear() { q = ""; platform = ""; category = "" }
}

/** GET /v1/market/jobs/mine: what the person posted, and the offers they made to others */
@Serializable
internal data class MyJobPosts(val posted: List<JobPost> = emptyList(), val offered: List<MyOffer> = emptyList())

@Serializable
internal data class MyOffer(val id: String = "", val price: Double = 0.0, val days: Double = 0.0, val status: String = "", val job: JobPost = JobPost())

internal fun LazyListScope.jobsSide(board: JobBoard, offers: List<MyOffer>, nav: Nav, onAnswer: (JobPost) -> Unit, onOffers: () -> Unit) {
    item(key = "ask") { AskForCreators { nav.open(MarketRoute.JobNew()) } }
    item(key = "job-filters") {
        val state = rememberLazyListState()
        LazyRow(Modifier.bleed(), state, PaddingValues(start = LocalSide.current, end = LocalSide.current, top = 2.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { PlatformChip(board.platform) { board.platform = it } }
            item { Chip("ทุกหมวด", board.category.isEmpty(), { board.category = "" }) }
            items(ShortCategories) { (id, name) -> Chip(name, board.category == id, { board.category = if (board.category == id) "" else id }) }
        }
    }
    if (offers.isNotEmpty()) item(key = "offers") {
        val won = offers.count { it.status == "accepted" }
        EdityCard(padding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), onClick = onOffers) {
            ListRow("ข้อเสนอที่คุณยื่นไว้", sub = "${offers.size} งาน " + if (won > 0) "แบรนด์รับแล้ว $won" else "รอแบรนด์ตัดสินใจ", icon = DuoIcon.Deal, chevron = true)
        }
    }
    loaded(board.list, skeleton = { CardSkeletons(340.dp) }) { page ->
        if (page.items.isEmpty()) item(key = "none") {
            EdityCard {
                EmptyState(
                    "ยังไม่มีประกาศที่ตรงเงื่อนไข", text = "ลองเลือกทุกหมวดหรือทุกช่องทาง ประกาศใหม่จะขึ้นที่หน้านี้", icon = DuoIcon.Megaphone,
                    action = if (board.filtered) "ล้างตัวกรอง" else null, onAction = board::clear,
                )
            }
        }
        else item(key = "count") { HowMany(page.total, "ประกาศ") }
        items(page.items, key = { it.id }, contentType = { "job" }) { job ->
            JobPostCard(job, { nav.open(MarketRoute.JobDetail(job.id)) }, { onAnswer(job) })
        }
        moreRows(board.list)
    }
}

/** where a post starts, in the place people look for it: a line to write in */
@Composable
private fun AskForCreators(onClick: () -> Unit) = EdityCard(padding = PaddingValues(12.dp), onClick = onClick, label = "ลงประกาศงาน") {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Session.user?.let { Avatar(it.name, it.image, size = 40.dp) }
        Text("กำลังหาครีเอเตอร์แบบไหน", Modifier.weight(1f).background(Palette.N100, Corner.pill).heightIn(min = 44.dp).padding(horizontal = 16.dp, vertical = 10.dp), color = Palette.Ink2)
    }
}

/** every channel, or one, picked from a list behind one chip */
@Composable
private fun PlatformChip(value: String, onPick: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    Chip(if (value.isEmpty()) "ทุกช่องทาง" else Labels.platforms[value].orEmpty(), value.isNotEmpty(), { open = true }, glyph = Glyph.Down)
    PickSheet(open, { open = false }, "ช่องทางที่ลง", listOf("" to "ทุกช่องทาง") + Labels.platforms.toList(), value, onPick)
}

@Composable
internal fun CardSkeletons(height: Dp, count: Int = 3, across: Int = 1) = Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) {
    repeat(count) { Row(horizontalArrangement = Arrangement.spacedBy(Space.cards)) { repeat(across) { Skeleton(Modifier.weight(1f).height(height), Corner.card) } } }
}

/** the offers someone made, each with what the brand did with it */
@Composable
internal fun MyOffersSheet(open: Boolean, onClose: () -> Unit, offers: List<MyOffer>) {
    val nav = LocalNav.current
    BottomSheet(open, onClose, "ข้อเสนอที่คุณยื่นไว้") {
        offers.forEachIndexed { i, o ->
            if (i > 0) Hairline()
            ListRow(
                o.job.title, sub = "${o.job.brandName} เสนอ ${baht(o.price)} ส่งใน ${o.days.whole} วัน", media = { Avatar(o.job.brandName, null, size = 44.dp) },
                onClick = { onClose(); nav.open(MarketRoute.JobDetail(o.job.id)) },
                trailing = {
                    if (o.status == "accepted") Tag("แบรนด์รับแล้ว", tone = TagTone.Good)
                    else if (!o.job.isOpen) Tag("ปิดรับแล้ว")
                    else Tag("รอแบรนด์", tone = TagTone.Sky)
                },
            )
        }
    }
}
