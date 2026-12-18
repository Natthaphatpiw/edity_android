package com.edity.app.make.styles

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.whole
import com.edity.app.core.generated.StylePack
import com.edity.app.core.session.Session
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.Resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.HowMany
import com.edity.app.design.IconTile
import com.edity.app.design.ListRow
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Space
import com.edity.app.design.Tag
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.moreRows
import com.edity.app.design.press
import com.edity.app.design.whole
import com.edity.app.make.TileBones
import com.edity.app.make.cut.sellsHere
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.Nav
import com.edity.app.safety.RemovedTag
import com.edity.app.safety.dimmed
import com.edity.app.safety.removed
import kotlinx.serialization.Serializable

@Serializable
internal class MyPacks(val made: List<StylePack> = emptyList(), val bought: List<StylePack> = emptyList(), val earningsNetThb: Double = 0.0)

internal val PackPrice = 99.0..299.0
/** what the author keeps of a sale */
internal const val PACK_SHARE = 75

/** the copy of a pack among the person's own styles goes onto the desk */
internal fun Nav.cutWith(pack: StylePack) = open(MakeRoute.Studio(reference = true, styleId = pack.id))

/** the style half of the template shelf */
internal fun LazyListScope.stylePacks(packs: PagedList<StylePack, Unit>, mine: Resource<MyPacks>?, columns: Int) {
    item(key = "about") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val nav = LocalNav.current
            Text("เก็บสไตล์ของครีเอเตอร์คนอื่นไว้ในบัญชี แล้วให้ Edity ตัดคลิปของคุณตามสไตล์นั้น", Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.Ink2)
            if (Session.signedIn) EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 4.dp)) {
                ListRow("สไตล์ของฉัน", sub = "สไตล์ที่ Edity อ่านจากคลิปและที่เก็บมา", icon = DuoIcon.Sliders, onClick = { nav.open(MakeRoute.MyStyles) })
            }
        }
    }
    whole.loaded(packs, skeleton = { TileBones(columns) }) { (others, total) ->
        if (others.isEmpty()) this@stylePacks.item(key = "none") {
            val nav = LocalNav.current
            EdityCard {
                EmptyState("ยังไม่มีสไตล์ให้เลือก", text = "สไตล์ที่ครีเอเตอร์คนอื่นแบ่งปันจะขึ้นที่นี่ ระหว่างนี้ให้ Edity เรียนสไตล์จากคลิปของคุณเองได้ในสตูดิโอ", icon = DuoIcon.Filter, action = "ไปที่สตูดิโอ") {
                    nav.open(MakeRoute.Studio(reference = true))
                }
            }
        }
        else item(key = "count") { HowMany(total, "สไตล์") }
        items(others.chunked(columns), key = { row -> row.first().id }) { row ->
            val nav = LocalNav.current
            Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { p -> PackTile(p, Modifier.weight(1f)) { nav.open(MakeRoute.StylePack(p.id)) } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        moreRows(packs)
    }
    if (mine != null) item(key = "mine") { Shared(mine.data ?: MyPacks()) }
}

@Composable
private fun PackTile(p: StylePack, modifier: Modifier, onClick: () -> Unit) = Column(modifier.press(Corner.field, onClick = onClick)) {
    PackFace(p, Modifier.fillMaxWidth().aspectRatio(9f / 16))
    Text(p.title, Modifier.padding(top = 8.dp), style = Type.Row.medium, maxLines = 1)
    Text(if (p.authorHandle.isEmpty()) p.authorName else "@${p.authorHandle}", style = Type.Sm, color = Palette.Ink2, maxLines = 1)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        NumberText(if (p.owned == true) "มีแล้ว" else if (p.price > 0) baht(p.price) else "ฟรี", style = if (p.price > 0 && p.owned != true) Type.Sm.medium else Type.Sm, color = if (p.price > 0 && p.owned != true) Palette.Ink else Palette.Ink2)
        if (p.sales > 0) NumberText("ใช้แล้ว ${count(p.sales)} คน", style = Type.Sm, color = Palette.Ink2)
    }
}

/** the styles this person gives away or sells */
@Composable
private fun Shared(mine: MyPacks) = EdityCard {
    val nav = LocalNav.current
    CardHead(
        "สไตล์ที่ฉันแบ่งปัน",
        sub = when {
            !sellsHere -> null
            mine.made.isEmpty() -> "แจกฟรี หรือขาย ${PackPrice.start.whole} ถึง ${PackPrice.endInclusive.whole} บาท ได้รับ $PACK_SHARE% ของทุกยอดขาย"
            mine.earningsNetThb > 0 -> "ได้รับจากการขายแล้ว ${baht(mine.earningsNetThb)}"
            else -> null
        },
    )
    mine.made.forEachIndexed { i, p ->
        if (i > 0) Hairline()
        ListRow(
            p.title, sub = "${if (p.price > 0) baht(p.price) else "ฟรี"} มีคนใช้ ${count(p.sales)} คน", chevron = true, onClick = { nav.open(if (p.removed) MakeRoute.StylePack(p.id) else MakeRoute.StyleShare(p.id)) },
            media = { if (p.sampleAfter.isNullOrEmpty()) IconTile(DuoIcon.Filter) else SampleFace(p.sampleAfter, Modifier.size(44.dp, 60.dp).dimmed(p.removed).clip(Corner.tag)) },
            trailing = if (p.removed) ({ RemovedTag() }) else if (p.status == "draft") ({ Tag("ปิดการขายอยู่") }) else null,
        )
    }
    PillButton(if (sellsHere) "แบ่งปันหรือขายสไตล์" else "แบ่งปันสไตล์", { nav.open(MakeRoute.StyleShare()) }, Modifier.padding(top = 12.dp), kind = ButtonKind.Line)
}
