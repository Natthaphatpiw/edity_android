package com.edity.app.make

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.StylePack
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.core.state.resource
import com.edity.app.design.ChipRow
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.HoldPlace
import com.edity.app.design.HowMany
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SearchField
import com.edity.app.design.Segmented
import com.edity.app.design.Skeleton
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.WIDE
import com.edity.app.design.coversAcross
import com.edity.app.design.loaded
import com.edity.app.design.moreRows
import com.edity.app.design.semibold
import com.edity.app.design.whole
import com.edity.app.design.windowWidthDp
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.home.TemplateTile
import com.edity.app.make.styles.MyPacks
import com.edity.app.make.styles.stylePacks
import com.edity.app.make.templates.ShelfOrders
import com.edity.app.make.templates.ShelfTemplate
import com.edity.app.make.templates.TemplateMaker
import com.edity.app.make.templates.templateShelf
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.PickPill
import com.edity.app.shared.tiles
import kotlinx.coroutines.delay

/** Ready layouts to fill with one's own clips and, behind the other half of the switch, editing styles of other creators */
@Composable
fun TemplatesScreen(route: MakeRoute.Templates) {
    val nav = LocalNav.current
    var styles by rememberSaveable { mutableStateOf(route.styles) }
    var category by rememberSaveable { mutableStateOf(route.category ?: "all") }
    var sort by rememberSaveable { mutableStateOf("recommended") }
    var words by rememberSaveable { mutableStateOf("") }
    var asked by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(words) {
        if (words.trim() == asked) return@LaunchedEffect
        delay(280)
        asked = words.trim()
    }
    // the list on screen stays until the one for the new choice is there
    val shelf = pages("templates", key = { it: ShelfTemplate -> it.template.id }, on = "templates") { templateShelf(it, sort, category.takeIf { it != "all" }, asked) }
    var shown by rememberSaveable { mutableStateOf("") }
    val query = "$sort|$category|$asked"
    LaunchedEffect(query) {
        if (shown != query && shown.isNotEmpty()) shelf.restart()
        shown = query
    }
    val packs = pages("packs", key = StylePack::id, on = "packs") { page<StylePack>(it, "/v1/style-packs", "others" to 1, "usable" to if (sellsHere) null else 1) }
    val mine = if (Session.signedIn) resource("my-packs", on = "packs") { Api.get<MyPacks>("/v1/style-packs/mine") } else null
    val list = rememberLazyListState()
    val columns = coversAcross(narrow = if (windowWidthDp >= 560) 3 else 2, gap = 12.dp)
    /** rows before the card of one's own clip */
    val first = if (windowWidthDp >= WIDE) 1 else 2
    HoldPlace(list, columns, if (styles) packs.items.map { it.id } else shelf.items.map { it.template.id })

    Page(
        if (styles) "สไตล์ตัดต่อ" else "เทมเพลตวิดีโอ",
        actions = if (styles) null else ({ RoundIconButton("สร้างเทมเพลตด้วย AI", { nav.open(MakeRoute.TemplateNew) }, glyph = Glyph.Plus, ink = true) }),
        onRefresh = { if (styles) { packs.refresh(); mine?.refresh() } else shelf.refresh() },
        state = list, wide = true,
    ) {
        item { Segmented(listOf(false to "เทมเพลต", true to "สไตล์ตัดต่อ"), styles, { styles = it }) }
        if (styles) stylePacks(packs, mine, columns)
        else templates(shelf, words, { words = it }, sort, { sort = it }, category, { category = it }, columns, first) { idea -> nav.open(MakeRoute.TemplateNew.also { if (idea.isNotBlank()) TemplateMaker.idea = idea }) }
    }
}

private fun LazyListScope.templates(
    shelf: PagedList<ShelfTemplate, Unit>, words: String, onWords: (String) -> Unit, sort: String, onSort: (String) -> Unit,
    category: String, onCategory: (String) -> Unit, columns: Int, first: Int, onMake: (String) -> Unit,
) {
    item(key = "find") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SearchField(words, onWords, placeholder = "ค้นหา เช่น รีวิวลิป, คาเฟ่")
            ChipRow(listOf("all" to "ทั้งหมด") + Labels.templateCategories.toList(), category, onCategory)
        }
    }
    whole.loaded(shelf, skeleton = { TileBones(columns) }) { (all, total) ->
        if (all.isEmpty()) {
            this@templates.item { EdityCard { EmptyState("ยังไม่มีเทมเพลตแบบนี้", text = "ลองให้ AI วางเทมเพลตจากไอเดียของคุณดู", icon = DuoIcon.Templates, action = "สร้างเทมเพลตด้วย AI") { onMake(words.trim()) } } }
            return@loaded
        }
        item(key = "count") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                HowMany(total, "เทมเพลต")
                PickPill("เรียงตาม", ShelfOrders.filter { sellsHere || it.first != "paid" }, sort, onSort)
            }
        }
        tiles(all.take(columns * first), columns)
        this@templates.item(key = "own clip") { FromOwnClip() }
        tiles(all.drop(columns * first), columns)
        moreRows(shelf)
    }
}

private fun LazyListScope.tiles(all: List<ShelfTemplate>, columns: Int) = items(all.chunked(columns), key = { row -> row.first().template.id }) { row ->
    val nav = LocalNav.current
    Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        row.forEach { t -> TemplateTile(t.template, Modifier.weight(1f), t.owned) { nav.open(MakeRoute.TemplateDetail(t.template.id)) } }
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
internal fun TileBones(columns: Int) = Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
    repeat(2) { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { repeat(columns) { Skeleton(Modifier.weight(1f).aspectRatio(9f / 16), Corner.field) } } }
}

/** no template fits, but there is a clip they like: the studio copies the cut of that one */
@Composable
private fun FromOwnClip() {
    val nav = LocalNav.current
    SkyCard(onClick = { nav.open(MakeRoute.Studio(reference = true)) }, padding = PaddingValues(start = Space.card, end = 12.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).align(Alignment.CenterVertically).padding(vertical = 20.dp)) {
                Text("มีคลิปที่ชอบอยู่แล้ว", style = Type.Xl.semibold)
                Text("ใส่คลิปนั้นเป็นต้นแบบ แล้ว Edity ตัดตามให้", Modifier.padding(top = 2.dp), style = Type.Sm, color = Palette.N700)
            }
            Star(Modifier.offset(y = 10.dp), size = 116.dp)
        }
    }
}
