package com.edity.app.employer

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.state.retain
import com.edity.app.design.Avatar
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.HoldPlace
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Segmented
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.cardsAcross
import com.edity.app.design.medium
import com.edity.app.employer.campaign.name
import com.edity.app.employer.find.BriefBox
import com.edity.app.employer.find.MatchStore
import com.edity.app.employer.find.creatorBrowse
import com.edity.app.hub.planner.open
import com.edity.app.market.Debounced
import com.edity.app.market.KeepFresh
import com.edity.app.market.work.HireBoard
import com.edity.app.market.work.HireFilterSheet
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav

/** Two ways to the same people: describe the work and let Edity propose, or look through the list with filters */
@Composable
fun FindScreen() {
    val nav = LocalNav.current
    var looks by rememberSaveable { mutableStateOf(false) }
    var filtering by rememberSaveable { mutableStateOf(false) }
    // the list is not read before somebody wants to look through it
    val board = if (looks) retain("creators") { scope -> HireBoard(scope, "").apply { show(true); list.reload() } } else null
    if (board != null) {
        KeepFresh(board.list)
        Debounced(board::question, board.list::restart)
    }
    val list = rememberLazyListState()
    val across = cardsAcross()
    HoldPlace(list, across, board?.list?.items.orEmpty().map { it.id })
    Page(
        "หาครีเอเตอร์", state = list, wide = true, onRefresh = board?.let { b -> { b.list.refresh() } },
        actions = { RoundIconButton("ครีเอเตอร์ที่เก็บไว้", { nav.open(EmployerRoute.Saved) }, icon = DuoIcon.Star) },
    ) {
        item("way") { Segmented(listOf(false to "ให้ AI ช่วยหา", true to "เลือกดูเอง"), looks, { looks = it }) }
        if (board != null) creatorBrowse(board, across, nav) { filtering = true }
        else {
            item("brief") {
                EdityCard {
                    CardHead("ให้ AI ช่วยหา", sub = "ได้รายชื่อไม่เกิน 5 คน เรียงตามความเข้ากับงาน พร้อมเหตุผลและสิ่งที่ควรเช็กก่อนจ้าง")
                    BriefBox(Modifier.padding(top = 14.dp), remembers = true)
                }
            }
            MatchStore.last?.takeIf { it.answer.results.isNotEmpty() }?.let { k -> item("last") { LastMatch(k) } }
        }
    }
    if (board != null) HireFilterSheet(filtering, { filtering = false }, board)
}

/** the way back to the last answer */
@Composable
private fun LastMatch(k: MatchStore.Kept) {
    val nav = LocalNav.current
    EdityCard(onClick = { nav.open(EmployerRoute.MatchResults) }) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ครีเอเตอร์ที่เข้ากับบรีฟนี้ ${k.answer.results.size} คน", style = Type.Base.medium)
                Text(k.request.brief, style = Type.Sm, color = Palette.Ink2, maxLines = 2)
            }
            Row(horizontalArrangement = Arrangement.spacedBy((-14).dp)) {
                k.answer.results.take(3).forEach { Avatar(it.creator.name, it.creator.avatar, Modifier.border(2.dp, Palette.Card, Corner.pill), size = 38.dp) }
            }
        }
    }
}
