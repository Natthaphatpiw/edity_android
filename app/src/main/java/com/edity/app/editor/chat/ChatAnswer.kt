package com.edity.app.editor.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CompileStats
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.editor.panels.PanelHint
import com.edity.app.editor.room.EditorModel
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun ChatWords(words: String, about: String?) = Column(Modifier.fillMaxWidth().padding(start = 36.dp), Arrangement.spacedBy(4.dp), Alignment.End) {
    if (about != null) Text("อ้างถึง: $about", style = Type.Xs, color = Palette.Ink2)
    Text(words, Modifier.background(Palette.NoteSky, RoundedCornerShape(18.dp, 6.dp, 18.dp, 18.dp)).padding(horizontal = 14.dp, vertical = 10.dp), color = Palette.SkyInk)
}

/** One line and one bar while Edity works; then what it did, what to know about it, and the way back */
@Composable
internal fun ChatAnswer(model: EditorModel, chat: EditorChat, r: ChatResult) = Column(
    Modifier.fillMaxWidth().padding(end = 20.dp).background(Palette.N100, RoundedCornerShape(6.dp, 18.dp, 18.dp, 18.dp)).padding(14.dp), Arrangement.spacedBy(10.dp),
) {
    if (!r.done) Working(chat, r.resumed)
    r.trouble?.let { Notice(it, tone = NoticeTone.Bad) }
    r.held?.let { h ->
        Text(h.line, style = Type.Sm, color = Palette.Ink2)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            h.action?.let { PillButton(it, chat::again, kind = ButtonKind.Line, size = ButtonSize.Small, enabled = !chat.busy) }
            PillButton("ไม่ทำต่อ", chat::giveUp, kind = ButtonKind.Quiet, size = ButtonSize.Small, enabled = !chat.busy)
        }
    }
    if (r.reply.isNotEmpty()) Text(r.reply)
    if (r.again != null) Column(Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.field).padding(start = 12.dp, end = 12.dp, top = 12.dp)) {
        Text("ตอนนี้คนใช้เยอะ น้อง Edity เลยตัดแบบด่วนให้ก่อน", style = Type.Sm.medium, color = Palette.SkyInk)
        LinkButton("ลองตัดใหม่อีกครั้ง", { chat.send("ลองตัดใหม่อีกครั้ง", whole = true, prompt = r.again) }, enabled = !chat.busy)
    }
    r.made?.let { Stats(it.stats) }
    if (r.warnings.isNotEmpty()) Notice(r.warnings.take(6).joinToString("\n"), tone = NoticeTone.Warn)
    if (chat.canUndo(r)) PillButton("ย้อนกลับ", { model.undo() }, kind = ButtonKind.Line, size = ButtonSize.Small, glyph = Glyph.Undo)
    if (r.made != null) PanelHint("แก้ต่อได้ทุกชิ้นบนไทม์ไลน์ หรือพิมพ์สั่งแก้ตรงนี้ได้เลย เช่น “ซับใหญ่ขึ้น” “ขอสั้นลงเหลือ 30 วิ”")
    r.bill?.let { Text(if (it.free) "บัญชีทดลองใช้: ไม่หักเครดิต (ปกติราว ${it.spent.whole})" else "ใช้ไป ${it.spent.whole} เครดิต เหลือ ${it.left.whole}", style = Type.Xs.tabular, color = Palette.Ink2) }
}

@Composable
private fun Working(chat: EditorChat, resumed: Boolean) {
    val doing = if (resumed) "กำลังทำต่อจากที่ค้างไว้" else "กำลังทำตามที่ขอ"
    val asks = chat.questions != null
    val part = min(99, (chat.shown * 100).roundToInt())
    Row(
        Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = if (asks) "น้อง Edity มีคำถาม" else doing; if (!asks) stateDescription = "$part%" },
        Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
    ) {
        Star(size = 44.dp, bob = !asks)
        Column(Modifier.weight(1f), Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                Text(if (asks) "ขอถามก่อนสักนิด ตอบด้านล่างได้เลย" else doing, Modifier.weight(1f), style = Type.Sm.medium)
                if (!asks) Text("$part%", style = Type.Sm.tabular, color = Palette.Ink2)
            }
            if (!asks) ProgressBar(chat.shown.coerceAtLeast(0.03f))
            if (!asks && chat.keeping) Text("ปิดแอปไปก่อนได้ กลับมาแล้วทำต่อให้", style = Type.Xs, color = Palette.Ink2)
        }
    }
}

@Composable
private fun Stats(s: CompileStats) = Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
    Fact("ความยาว", "${s.originalDuration.whole}→${s.finalDuration.whole} วิ", Modifier.weight(1f))
    Fact("ข้อความ/ซับ", (s.captions + s.texts).whole, Modifier.weight(1f))
    Fact("เสียง/เอฟเฟกต์", (s.sfx + s.music + s.zooms + s.effects).whole, Modifier.weight(1f))
}

@Composable
private fun Fact(label: String, value: String, modifier: Modifier) = Column(modifier.background(Palette.Card, Corner.tile).padding(horizontal = 4.dp, vertical = 8.dp).semantics(mergeDescendants = true) { }, horizontalAlignment = Alignment.CenterHorizontally) {
    Text(value, style = Type.Sm.semibold.tabular, maxLines = 1)
    Text(label, style = Type.Xs, color = Palette.Ink2, maxLines = 1)
}
