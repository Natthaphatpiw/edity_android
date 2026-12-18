package com.edity.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.generated.ClipTemplate
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.NetImage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.PairRow
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Segmented
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.WIDE
import com.edity.app.design.kept
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.whole
import com.edity.app.design.windowWidthDp
import com.edity.app.make.home.TemplateTile
import com.edity.app.market.hire.TileGrid
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.safety.RemovedTag
import com.edity.app.safety.dimmed
import com.edity.app.safety.removed
import com.edity.app.shared.Facts
import kotlinx.serialization.Serializable

@Serializable
private data class Mine(val made: List<ClipTemplate> = emptyList(), val saved: List<ClipTemplate> = emptyList(), val bought: List<ClipTemplate> = emptyList(), val earnings: Double = 0.0)

private enum class Shelf { Made, Bought, Saved }

/** Templates this person made, unlocked or kept, with what the paid ones earned */
@Composable
fun MyTemplatesScreen() {
    val nav = LocalNav.current
    val mine = resource("my templates", on = "my templates") { Api.get<Mine>("/v1/templates/mine") }
    val change = action("change template")
    var shelf by rememberSaveable { mutableStateOf(Shelf.Made) }
    var deleting by remember { mutableStateOf<ClipTemplate?>(null) }
    fun publish(t: ClipTemplate, on: Boolean) = change.run {
        try {
            Api.patch<Unit>("/v1/templates/${t.id}", json("publish" to on))
            Toasts.show(if (on) "เผยแพร่แล้ว" else "เลิกเผยแพร่แล้ว")
            Changes.tell("templates")
            mine.refresh()
        } catch (e: ApiException) {
            Toasts.show(e.message)
        }
    }
    val wide = windowWidthDp >= WIDE
    Page(
        "เทมเพลตของฉัน", wide = true, onRefresh = mine::refresh,
        actions = { RoundIconButton("สร้างเทมเพลตใหม่", { nav.open(MakeRoute.TemplateNew) }, glyph = Glyph.Plus, ink = true) },
    ) {
        loaded(mine, skeleton = { EdityCard { SkeletonRows(4, height = 96.dp) } }) { m ->
            if (m.made.isEmpty() && m.bought.isEmpty() && m.saved.isEmpty()) {
                item(key = "none") { EdityCard { EmptyState("ยังไม่มีเทมเพลตในบัญชีนี้", text = "กดบันทึกไว้จากหน้าเทมเพลต หรือสร้างจากไอเดียของคุณ แล้วจะรวมอยู่ที่นี่", icon = DuoIcon.Templates, action = "ดูเทมเพลต", onAction = { nav.open(MakeRoute.Templates()) }) } }
                return@loaded
            }
            if (m.earnings > 0) item(key = "earned") { SkyCard { PairRow("ส่วนแบ่งจากเทมเพลตพรีเมียม", baht(m.earnings), strong = true) } }
            item(key = "shelf") { Segmented(listOf(Shelf.Made to "ที่ฉันสร้าง", Shelf.Bought to "ปลดล็อกไว้", Shelf.Saved to "บันทึกไว้"), shelf, { shelf = it }) }
            when (shelf) {
                Shelf.Made -> item(key = "made") {
                    EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 4.dp)) {
                        if (m.made.isEmpty()) EmptyState("ยังไม่ได้สร้างเทมเพลต", text = "เล่าไอเดีย แล้วให้ AI ช่วยวางให้", icon = DuoIcon.Templates, action = "สร้างเทมเพลตใหม่", onAction = { nav.open(MakeRoute.TemplateNew) })
                        m.made.forEachIndexed { i, t -> if (i > 0) Hairline(); OwnTemplate(t, onOpen = { nav.open(MakeRoute.TemplateDetail(t.id)) }, onPublish = { publish(t, it) }, onDelete = { deleting = t }) }
                    }
                }
                Shelf.Bought -> (if (m.bought.isEmpty()) this else whole).item(key = "bought") { ShelfTiles(m.bought, wide, owned = true, "ยังไม่มีเทมเพลตที่ปลดล็อก") }
                Shelf.Saved -> (if (m.saved.isEmpty()) this else whole).item(key = "saved") { ShelfTiles(m.saved, wide, owned = false, "ยังไม่มีเทมเพลตที่บันทึกไว้") }
            }
        }
    }
    val t = kept(deleting)
    AskDialog(
        deleting != null, { deleting = null; change.error = null }, "ลบเทมเพลต ${t?.title.orEmpty()}?", "ลบเทมเพลต",
        {
            if (t != null) change.run {
                Api.delete<Unit>("/v1/templates/${t.id}")
                deleting = null
                Toasts.show("ลบเทมเพลตแล้ว")
                Changes.tell("templates")
                mine.refresh()
            }
        },
        text = "ลบแล้วเอากลับมาไม่ได้ ถ้าแค่ไม่อยากให้คนอื่นเห็น ให้เลิกเผยแพร่แทน", kind = ButtonKind.Delete, cancel = "ไม่ลบ", busy = change.busy, content = change.error?.let { e -> { Notice(e.message, tone = NoticeTone.Bad) } },
    )
}

@Composable
private fun ShelfTiles(items: List<ClipTemplate>, wide: Boolean, owned: Boolean, empty: String) {
    val nav = LocalNav.current
    if (items.isEmpty()) EdityCard { EmptyState(empty, icon = DuoIcon.Templates, action = "ดูเทมเพลต", onAction = { nav.open(MakeRoute.Templates()) }) }
    else TileGrid(items, narrow = if (wide) 180.dp else 140.dp) { t, m -> TemplateTile(t, m, owned) { nav.open(MakeRoute.TemplateDetail(t.id)) } }
}

/** one of their own: how it is doing, and the menu to publish, take back or delete it */
@Composable
private fun OwnTemplate(t: ClipTemplate, onOpen: () -> Unit, onPublish: (Boolean) -> Unit, onDelete: () -> Unit) {
    val live = t.status == "published"
    var more by remember { mutableStateOf(false) }
    Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).press(Corner.field, onClick = onOpen), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            NetImage(t.cover, Modifier.size(54.dp, 96.dp).dimmed(t.removed), shape = Corner.tile)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t.title, style = Type.Base.medium, maxLines = 2)
                Facts(if (t.price > 0) baht(t.price) else "ฟรี", "ใช้แล้ว ${count(t.uses)} ครั้ง")
                if (t.removed) RemovedTag()
                else Tag(if (live) "เผยแพร่อยู่" else "ฉบับร่าง", tone = if (live) TagTone.Good else TagTone.Plain)
            }
        }
        Box {
            RoundIconButton("เพิ่มเติม ${t.title}", { more = true }, glyph = Glyph.MoreVertical)
            Menu(more, { more = false }, listOfNotNull(
                if (t.removed) null else MenuItem(if (live) "เลิกเผยแพร่" else "เผยแพร่", glyph = if (live) Glyph.EyeOff else Glyph.Eye) { onPublish(!live) },
                MenuItem("ลบเทมเพลต", glyph = Glyph.Trash, danger = true, onClick = onDelete),
            ))
        }
    }
}
