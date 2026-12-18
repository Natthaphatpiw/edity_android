package com.edity.app.editor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.edity.app.design.ButtonSize
import com.edity.app.design.Chip
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.focusEdge
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.panels.AiNotice
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import com.edity.app.nav.LocalNav

private val firstAsks = listOf(
    "ตัดต่อคลิปรีวิวน้ำหอมอันนี้ให้ดูน่าสนใจหน่อย สำหรับกลุ่มวัยรุ่นที่ชอบน้ำหอม", "ทำเป็นคลิปขายของ TikTok Shop ยาวไม่เกิน 45 วิ มีราคาและปุ่มกดตะกร้า",
    "ตัดช่วงเงียบกับคำว่า เอ่อ อ่า ออก ใส่ซับให้ครบ เน้นคำสำคัญ", "ทำเวอร์ชัน Lemon8 มินิมอล โทนพาสเทล เพลงชิล ๆ",
)
private val laterAsks = listOf("เฮดไลน์ให้เล็กลงหน่อย แล้วขยับมาตรงกลาง", "ซับทั้งหมดใหญ่ขึ้นอีกนิด", "เพลงเบาลงหน่อย", "ใส่เสียงวิบวับตอนโชว์ขวด", "ขอสั้นลงเหลือ 30 วิ")
private val styles = listOf("kol-review" to "ป้ายยา KOL", "beauty-glam" to "บิวตี้/น้ำหอม", "teen-fast" to "วัยรุ่นเร็วปัง", "tiktok-shop" to "ขายของ", "honest-review" to "รีวิวจริงใจ", "lemon8-minimal" to "Lemon8 มินิมอล")

/** Talking with Edity in the tool's place, with the picture still in sight: type what the clip needs, answer its questions, see what changed */
@Composable
internal fun ChatPanel(model: EditorModel, chat: EditorChat) {
    var ideas by rememberSaveable { mutableStateOf(true) }
    val list = rememberLazyListState()
    val field = remember { FocusRequester() }
    val asks = chat.questions
    // the newest is in sight; questions and a finished answer are read from their first line
    LaunchedEffect(chat.lines.size, chat.busy, asks) {
        if (chat.lines.isEmpty()) return@LaunchedEffect
        list.animateScrollToItem(if (asks != null) chat.lines.size else chat.lines.lastIndex)
    }
    Column(Modifier.fillMaxSize()) {
        ChatHead(model, chat, ideas) { ideas = it }
        Hairline()
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (chat.lines.isEmpty()) item("hello") { Hello(model, chat) }
            items(chat.lines, key = { it.id }) { l -> if (l.result != null) ChatAnswer(model, chat, l.result) else ChatWords(l.words.orEmpty(), l.about) }
            if (asks != null) item("questions") { ChatQuestions(asks, chat::reply) }
            if (!chat.busy && ideas) items(if (chat.edited) laterAsks else firstAsks, key = { it }) { t ->
                Text(t, Modifier.background(Palette.N100, Corner.inner).press(Corner.inner) { chat.draft = t; runCatching { field.requestFocus() } }.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 12.dp), style = Type.Sm, color = Palette.Ink2)
            }
        }
        Hairline()
        ChatFoot(model, chat, field)
    }
}

@Composable
private fun ChatHead(model: EditorModel, chat: EditorChat, ideas: Boolean, onIdeas: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp, top = 6.dp, bottom = 6.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
    var menu by remember { mutableStateOf(false) }
    Star(size = 36.dp)
    Column(Modifier.weight(1f)) {
        Heading("น้อง Edity", style = Type.Base.semibold, maxLines = 1)
        Text("ผู้ช่วย AI ${if (chat.busy) "กำลังทำตามที่ขอ" else "พิมพ์สั่งตัดต่อได้เลย"}", style = Type.Xs, color = Palette.Ink2, maxLines = 1)
    }
    Box {
        RoundIconButton("ตัวเลือกของแชต", { menu = true }, glyph = Glyph.MoreVertical)
        Menu(menu, { menu = false }, buildList {
            add(MenuItem(if (ideas) "ซ่อนตัวอย่างคำสั่ง" else "แสดงตัวอย่างคำสั่ง", glyph = if (ideas) Glyph.EyeOff else Glyph.Eye) { onIdeas(!ideas) })
            if (chat.lines.isNotEmpty() && !chat.busy) add(MenuItem("เริ่มแชตใหม่", glyph = Glyph.Edit) { chat.clear() })
            if (EditorTips.off) add(MenuItem("เปิดเกร็ดจากน้อง Edity อีกครั้ง", glyph = Glyph.Info) { EditorTips.turn(false) })
        })
    }
    PillButton("เสร็จ", { model.panel = EditorPanel.Timeline }, size = ButtonSize.Small)
}

@Composable
private fun Hello(model: EditorModel, chat: EditorChat) = Column(Modifier.fillMaxWidth().background(Palette.N100, Corner.inner).padding(16.dp), Arrangement.spacedBy(6.dp)) {
    Text(if (chat.edited) "อยากแก้ตรงไหน บอกได้เลย" else "อยากได้คลิปแบบไหน บอกได้เลย", style = Type.Base.semibold)
    Text(
        if (chat.edited) "พิมพ์เหมือนบอกคนตัดต่อ เช่น “ตัวหนังสือคำว่า … ให้เล็กลงแล้วขยับมาตรงกลาง” หรือแตะเลือกชิ้นบนจอก่อนแล้วค่อยพิมพ์สั่ง"
        else "พิมพ์เป็นภาษาธรรมดา น้อง Edity จะตัดต่อลงไทม์ไลน์ให้ แก้ต่อเองได้ทุกชิ้น และกดย้อนกลับได้ตลอด",
        style = Type.Sm, color = Palette.Ink2,
    )
    if (model.project.assets.none { it.isVideo }) LinkButton("เพิ่มวิดีโอที่แท็บ “คลิป” ก่อนนะ", { model.panel = EditorPanel.Media })
}

@Composable
private fun ChatFoot(model: EditorModel, chat: EditorChat, field: FocusRequester) = Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), Arrangement.spacedBy(8.dp)) {
    val nav = LocalNav.current
    val focus = LocalFocusManager.current
    var picking by rememberSaveable { mutableStateOf(false) }
    if (!chat.edited && picking) Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        styles.forEach { (id, name) -> Chip(name, chat.style == id, { chat.style = if (chat.style == id) null else id }) }
    }
    model.clip?.let { c ->
        Row(Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.field).padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("กำลังเลือก: ${nameOf(c)}", Modifier.weight(1f), style = Type.Sm, color = Palette.SkyInk, maxLines = 1)
            Box(Modifier.size(48.dp).press(Corner.pill) { model.select(emptyList()) }.semantics { contentDescription = "ยกเลิกการเลือก" }, contentAlignment = Alignment.Center) { Icon(Glyph.Close, size = 16.dp, tint = Palette.SkyInk) }
        }
    }
    AiNotice("ผู้ช่วย AI")
    val touch = remember { MutableInteractionSource() }
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.Bottom) {
        BasicTextField(
            chat.draft, { chat.draft = it },
            Modifier.weight(1f).focusRequester(field).semantics { contentDescription = "ข้อความถึงน้อง Edity" },
            textStyle = Type.Base.copy(color = Palette.Ink), maxLines = 5, cursorBrush = SolidColor(Palette.Ink), interactionSource = touch,
            decorationBox = { inner ->
                Box(Modifier.background(Palette.N100, Corner.inner).focusEdge(touch, Corner.inner).heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (chat.draft.isEmpty()) Text(if (chat.edited) "อยากแก้อะไร พิมพ์บอกได้เลย" else "พิมพ์สิ่งที่อยากได้ เช่น ตัดคลิปรีวิวน้ำหอมให้น่าสนใจสำหรับวัยรุ่น", color = Palette.Muted, maxLines = 2)
                    inner()
                }
            },
        )
        if (chat.busy) RoundAct("หยุด", Palette.Ink, true, { Box(Modifier.size(14.dp).background(Color.White, Corner.tag)) }, chat::stop)
        else RoundAct("ส่ง", Palette.SkyDeep, chat.draft.isNotBlank(), { Icon(Glyph.Up, size = 22.dp, tint = Color.White, weight = 2.6f) }) { focus.clearFocus(); nav.withAccount("สั่งน้อง Edity ตัดต่อ") { chat.send(chat.draft) } }
    }
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        if (!chat.edited) Chip("แนวคลิป", picking || chat.style != null, { picking = !picking }) else Box(Modifier)
        TierPick(chat)
    }
}

@Composable
private fun RoundAct(label: String, ground: Color, enabled: Boolean, sign: @Composable () -> Unit, onClick: () -> Unit) = Box(
    Modifier.size(48.dp).background(if (enabled) ground else Palette.N300, Corner.pill).press(Corner.pill, enabled = enabled, onInk = true, onClick = onClick).semantics { contentDescription = label },
    contentAlignment = Alignment.Center,
) { sign() }

@Composable
private fun TierPick(chat: EditorChat) = Box {
    var open by remember { mutableStateOf(false) }
    val name = if (chat.tier == "pro") "โปร" else "สมดุล"
    Row(
        Modifier.press(Corner.pill, enabled = !chat.busy) { open = true }.semantics { contentDescription = "โหมดตัดต่อ"; stateDescription = name }.heightIn(min = 48.dp).padding(horizontal = 12.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
    ) {
        Text("โหมด$name", style = Type.Sm.medium)
        Icon(Glyph.Down, size = 14.dp, tint = Palette.Muted)
    }
    Menu(open, { open = false }, listOf("pro" to "โปร ดูคลิปและตรวจงานครบทุกขั้น", "balanced" to "สมดุล ไวและประหยัดเครดิตลงราว 30%").map { (id, text) -> MenuItem(text, glyph = if (chat.tier == id) Glyph.Check else null) { chat.tier = id } })
}
