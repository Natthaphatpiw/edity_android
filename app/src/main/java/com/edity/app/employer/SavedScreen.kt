package com.edity.app.employer

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.HoldPlace
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.cards
import com.edity.app.design.cardsAcross
import com.edity.app.design.loaded
import com.edity.app.design.whole
import com.edity.app.hub.planner.open
import com.edity.app.market.hire.CreatorTile
import com.edity.app.market.work.CardSkeletons
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute

/** creators the employer starred, newest first */
@Composable
fun SavedScreen() {
    val nav = LocalNav.current
    // not on "saved": a star taken off by mistake stays in view to be put back
    val list = resource("saved creators") { Api.get<Paged<CreatorCard>>("/v1/employer/saved") }
    val place = rememberLazyListState()
    val across = cardsAcross()
    HoldPlace(place, across, list.data?.items.orEmpty().map { it.id })
    Page(
        "ครีเอเตอร์ที่เก็บไว้", state = place, wide = true, onRefresh = { list.refresh() },
        actions = { RoundIconButton("หาครีเอเตอร์เพิ่ม", { nav.open(EmployerRoute.Find) }, glyph = Glyph.Plus, ink = true) },
    ) {
        loaded(list, { CardSkeletons(200.dp) }) { p ->
            if (p.items.isEmpty()) item("empty") {
                EdityCard { EmptyState("ยังไม่ได้เก็บครีเอเตอร์คนไหน", text = "กดรูปดาวท้ายแถวของครีเอเตอร์ หรือปุ่มเก็บไว้ก่อนในผลที่ AI หาให้", icon = DuoIcon.Star, action = "ไปหาครีเอเตอร์", onAction = { nav.open(EmployerRoute.Find) }) }
            } else {
                whole.item("head") { Text("เก็บไว้ ${p.items.size} คน กดดาวอีกครั้งเพื่อเอาออก ผู้ติดตามและยอดดูเป็นตัวเลขที่ครีเอเตอร์กรอกเอง", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700) }
                cards(p.items, across, key = { it.id }) { c, m -> CreatorTile(c.copy(saved = true), m) { nav.open(MarketRoute.CreatorDetail(c.handle)) } }
            }
        }
    }
}
