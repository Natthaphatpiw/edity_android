package com.edity.app.hub.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.MediaKitConfig
import com.edity.app.core.generated.PortfolioItem
import com.edity.app.design.ButtonKind
import com.edity.app.design.Corner
import com.edity.app.design.Hairline
import com.edity.app.design.KitTheme
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.NetImage
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Segmented
import com.edity.app.design.Space
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Tick
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.hub.planner.open
import com.edity.app.market.FormCard
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.safety.removed

/** what the public page shows and how it looks */
@Composable
internal fun KitDesign(source: KitSource, c: MediaKitConfig, onChange: (MediaKitConfig) -> Unit) {
    val nav = LocalNav.current
    Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) {
        FormCard("สิ่งที่แสดง", sub = "ชื่อ รูป แนะนำตัว และช่องทาง มาจากโปรไฟล์ของคุณ") {
            val tagline = source.kit?.creator?.tagline.orEmpty()
            TextArea(c.headline, { onChange(c.copy(headline = it)) }, label = "ประโยคใต้ชื่อ (ไม่บังคับ)", help = if (tagline.isEmpty()) "บอกแบรนด์ว่าคุณทำคลิปแนวไหนให้ใครดู" else "ไม่ใส่จะใช้คำโปรยในโปรไฟล์: $tagline", minLines = 1, maxLines = 3, maxLength = 120)
            Column {
                SwitchRow("ผู้ติดตามและยอดดูเฉลี่ย", c.showStats, { onChange(c.copy(showStats = it)) }, sub = "เมื่อโพสต์จากแพลนเนอร์มียอดดูครบ 3 คลิป ยอดดูเฉลี่ยจะคิดจากโพสต์จริงแทนตัวเลขในโปรไฟล์")
                Hairline()
                SwitchRow("เรตการ์ด", c.showRateCard, { onChange(c.copy(showRateCard = it)) }, sub = "ดึงจากบริการที่เปิดขายอยู่")
                if (c.showRateCard && source.services.none { it.status == "published" && !it.removed }) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ยังไม่มีบริการที่เปิดขาย", style = Type.Sm, color = Palette.Ink2)
                    LinkButton("ไปตั้งราคา", { nav.open(HubRoute.Services) })
                }
                Hairline()
                SwitchRow("ปุ่มขอใบเสนอราคา", c.showInquiry, { onChange(c.copy(showInquiry = it)) }, sub = "แบรนด์ฝากชื่อและช่องทางติดต่อไว้ แล้วขึ้นเป็นงานใหม่ในแพลนเนอร์ของคุณ")
            }
        }
        FormCard("คลิปที่อยากให้เห็นก่อน", sub = "เลือกได้ $KitClipsMost คลิป ตามลำดับที่กด ถ้าไม่เลือก จะใช้คลิปที่ยอดดูสูงสุด") {
            val picked = source.featured(c)
            if (source.clips.isEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("ยังไม่มีผลงาน", style = Type.Sm, color = Palette.Ink2)
                PillButton("เพิ่มผลงาน", { nav.open(HubRoute.Portfolio()) }, kind = ButtonKind.Line)
            }
            source.clips.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { p -> KitClipPick(p, picked.indexOf(p.id) + 1, picked.size >= KitClipsMost, Modifier.weight(1f)) { onChange(c.copy(featuredIds = if (p.id in picked) picked - p.id!! else picked + p.id!!)) } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Labelled("การวางคลิป") { Segmented(listOf("grid" to "เท่ากันทุกคลิป", "spotlight" to "คลิปแรกใหญ่"), c.layout, { onChange(c.copy(layout = it)) }) }
        }
        FormCard("สีของหน้า") {
            KitTheme.Names.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { row.forEach { (id, name) -> ThemeTile(id, name, c.accent, c.theme == id, Modifier.weight(1f)) { onChange(c.copy(theme = id)) } } }
            }
            KitAccents(c.accent) { onChange(c.copy(accent = it)) }
        }
    }
}

/** a piece of the portfolio; [place] is its turn on the page, 0 when it was not picked */
@Composable
private fun KitClipPick(p: PortfolioItem, place: Int, full: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val open = place > 0 || !full
    Column(
        modifier.alpha(if (open) 1f else 0.45f).press(Corner.tile, open, onClick = onClick).clearAndSetSemantics { contentDescription = p.title; stateDescription = if (place > 0) "ลำดับที่ $place" else "ไม่ได้เลือก"; selected = place > 0 },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.then(if (place > 0) Modifier.border(2.dp, Palette.Ink, Corner.field) else Modifier).padding(4.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(9f / 16f).background(Palette.N800, Corner.tile), contentAlignment = Alignment.Center) {
                if (p.thumb.isEmpty()) Text(p.title, Modifier.padding(8.dp), style = Type.Xs, color = Palette.Card, align = TextAlign.Center, maxLines = 4) else NetImage(p.thumb, Modifier.fillMaxSize(), shape = Corner.tile)
            }
            if (place > 0) Box(Modifier.padding(6.dp).size(26.dp).background(Palette.Ink, Corner.pill), contentAlignment = Alignment.Center) { NumberText("$place", style = Type.Sm.semibold, color = Palette.Card) }
        }
        Text(p.title, Modifier.padding(horizontal = 4.dp), style = Type.Sm, maxLines = 2)
    }
}

/** the page in small: its sky, one card, a name and the button */
@Composable
private fun ThemeTile(id: String, name: String, accent: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val t = KitTheme.of(id, accent)
    Column(modifier.border(if (on) 2.dp else 1.dp, if (on) Palette.Ink else Palette.N200, Corner.inner).press(Corner.inner, role = Role.RadioButton, label = "พื้นหน้า $name", onClick = onClick).semantics { selected = on }.padding(8.dp)) {
        Box(Modifier.clip(Corner.tile).background(t.ground).background(Brush.verticalGradient(listOf(t.accent.copy(alpha = 0.38f), t.accent.copy(alpha = 0f)))).border(1.dp, t.line, Corner.tile).padding(start = 10.dp, end = 10.dp, top = 16.dp, bottom = 12.dp)) {
            Column(Modifier.fillMaxWidth().background(t.fill, Corner.tag).border(1.dp, t.line, Corner.tag).padding(10.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Spacer(Modifier.size(66.dp, 6.dp).background(t.ink, Corner.pill))
                Spacer(Modifier.fillMaxWidth().height(15.dp).background(t.accent, Corner.pill))
            }
        }
        Row(Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp).heightIn(min = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f), style = Type.Row.medium)
            if (on) Tick()
        }
    }
}
