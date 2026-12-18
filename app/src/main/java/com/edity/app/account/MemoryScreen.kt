package com.edity.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CreatorMemory
import com.edity.app.core.generated.CreatorMemoryHabits
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.MemoryEvent
import com.edity.app.core.generated.StyleProfile
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.state.Action
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Space
import com.edity.app.design.SwitchRow
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.make.cut.CutDesk
import com.edity.app.market.Points
import com.edity.app.market.work.CardSkeletons
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.Tab
import kotlin.math.round

/** What the AI remembers about this person: the rules they typed, the styles they kept, what it noticed by itself */
@Composable
fun MemoryScreen() {
    val memory = resource("memory", on = "memory") { Api.get<CreatorMemory>("/v1/me/memory") }
    val switch = action("switch")
    val forget = action("forget")
    var forgetting by rememberSaveable { mutableStateOf(false) }
    /** every change answers with the whole memory, and the studio reads it again */
    suspend fun change(call: suspend () -> CreatorMemory) {
        memory.data = call()
        try { CutDesk.loadMemory() } catch (_: ApiException) { }
    }
    fun turn(on: Boolean) {
        val before = memory.data?.takeIf { !switch.busy } ?: return
        memory.data = before.copy(enabled = on)
        switch.run(Action.WORD) {
            try {
                change { Api.put("/v1/me/memory/enabled", json("enabled" to on)) }
            } catch (e: ApiException) {
                memory.data = before
                Toasts.show(e.message)
            }
        }
    }
    Page("สิ่งที่ AI จำ", onRefresh = memory::refresh) {
        loaded(memory, skeleton = { CardSkeletons(190.dp) }) { m ->
            item(key = "lead") { Text("แก้หรือลบข้อไหนก็ได้ ข้อที่คุณพิมพ์บอกใน “กฎของฉัน” สำคัญที่สุด จะปิดความจำไว้ชั่วคราวโดยไม่ลบก็ได้", Modifier.padding(horizontal = 4.dp), color = Palette.N700) }
            item(key = "switch") {
                EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 10.dp)) {
                    SwitchRow(
                        "ให้ AI ใช้ความจำตอนตัดคลิป", m.enabled, ::turn, saved = switch.done,
                        sub = if (m.enabled) "เปิดอยู่ Edity อ่านโน้ตด้านล่างก่อนตัด และจดสิ่งที่คุณแก้ไว้ใช้ครั้งหน้า" else "ปิดอยู่ Edity จะตัดเหมือนเพิ่งรู้จักคุณ ไม่อ่านและไม่จดอะไรเพิ่ม เหมาะกับตอนอยากลองแนวใหม่ ข้อมูลด้านล่างยังอยู่ เปิดกลับมาใช้ต่อได้",
                    )
                }
            }
            val dim = Modifier.alpha(if (m.enabled) 1f else 0.6f)
            item(key = "rules") { MyRules(m.notes, dim) { lines -> change { Api.put("/v1/me/memory/notes", json("notes" to lines)) } } }
            item(key = "styles") { KeptStyles(m.styles, dim) }
            item(key = "habits") { Habits(m.habits, dim) }
            item(key = "events") { Events(m.events, dim) }
            if (m.styles.isNotEmpty() || m.notes.isNotEmpty() || m.habits.edits > 0) item(key = "forget") { PillButton("ให้ลืมทั้งหมด", { forgetting = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Danger) }
        }
    }
    AskDialog(
        forgetting, { forgetting = false }, "ลบทุกอย่างที่จำไว้?", "ลบทั้งหมด",
        { forget.run { change { Api.delete("/v1/me/memory") }; forgetting = false; Toasts.show("ลืมทั้งหมดแล้ว") } },
        kind = ButtonKind.Delete, cancel = "ไม่ลบ", busy = forget.busy, content = forget.error?.let { e -> { Notice(e.message, tone = NoticeTone.Bad) } },
    )
}

/** the rules a person typed for the AI, one per line, at most twenty */
@Composable
private fun MyRules(notes: List<String>, modifier: Modifier, onSave: suspend (List<String>) -> Unit) {
    var text by rememberSaveable(notes) { mutableStateOf(notes.joinToString("\n")) }
    val save = action("save rules")
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.take(20)
    EdityCard(modifier) {
        CardHead("กฎของฉัน")
        TextArea(text, { text = it; save.error = null }, Modifier.padding(top = 12.dp), label = "บรรทัดละข้อ", placeholder = "ยังไม่มีกฎ พิมพ์ได้เลย", help = "เช่น “ไม่ชอบเพลงดังกลบเสียงพูด” “ปิดท้ายด้วยชวนกดตะกร้าทุกครั้ง”", error = save.error?.message, minLines = 5, maxLines = 14)
        if (lines != notes || save.done) PillButton("บันทึกกฎ", { save.run { onSave(lines) } }, Modifier.padding(top = 12.dp), busy = save.busy, done = save.done)
    }
}

/** the styles by name; renaming, the main one and deleting are done on their own page */
@Composable
private fun KeptStyles(styles: List<StyleProfile>, modifier: Modifier) {
    val nav = LocalNav.current
    EdityCard(modifier) {
        CardHead("สไตล์จากคลิปตัวอย่าง")
        if (styles.isEmpty()) {
            Text("ยังไม่มีสไตล์ที่บันทึกไว้ ส่งคลิปต้นแบบในตัดคลิปด้วย AI แล้วกด “จำสไตล์นี้”", Modifier.padding(top = 4.dp, bottom = 12.dp), style = Type.Sm, color = Palette.Ink2)
            PillButton("ตัดคลิปด้วย AI", { nav.openTab(Tab.Edity) }, kind = ButtonKind.Line)
        } else styles.forEachIndexed { i, s ->
            if (i > 0) Hairline()
            ListRow(s.name, sub = "จาก ${s.sourceName} เมื่อ ${thDate(s.createdAt)}", onClick = { nav.open(MakeRoute.MyStyles) }, chevron = true) { if (s.isDefault) Tag("สไตล์หลัก", tone = TagTone.Sky) }
        }
    }
}

@Composable
private fun Habits(h: CreatorMemoryHabits, modifier: Modifier) {
    fun most(counts: Map<String, Double>, labels: Map<String, String>) = counts.maxByOrNull { it.value }?.let { labels[it.key] }
    val lines = listOfNotNull(
        if (h.edits > 0) "ตัดกับ Edity มาแล้ว ${h.edits.whole} คลิป" else null,
        h.avgSfxPct?.let { "เสียงเอฟเฟกต์เฉลี่ย ${round(it).whole}%" },
        most(h.captionModes, Labels.captionMode)?.let { "ซับ: $it" },
        most(h.musicModes, Labels.musicMode)?.let { "เพลง: $it" },
        most(h.pacing, Labels.pacing)?.let { "จังหวะ: $it" },
    )
    EdityCard(modifier) {
        CardHead("สิ่งที่สังเกตได้จากงานของคุณ")
        if (lines.isEmpty()) Text("ยังไม่มี ตัดครบหนึ่งคลิปแล้ว Edity จะเริ่มจดว่าคุณชอบซับ เพลง และจังหวะแบบไหน", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Ink2)
        else Points(lines, Modifier.padding(top = 10.dp))
    }
}

private val EventKinds = mapOf("clarify" to "ตอบคำถาม", "revise" to "ขอแก้", "style" to "บันทึกสไตล์", "template" to "เทมเพลต")

@Composable
private fun Events(events: List<MemoryEvent>, modifier: Modifier) {
    EdityCard(modifier) {
        CardHead("ล่าสุด")
        if (events.isEmpty()) Text("ยังไม่มีบันทึก", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Ink2)
        events.take(8).forEachIndexed { i, e ->
            if (i > 0) Hairline()
            Column(Modifier.semantics(mergeDescendants = true) {}.padding(vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(EventKinds[e.kind] ?: e.kind, Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
                    Text(thDate(e.at), style = Type.Sm, color = Palette.Ink2)
                }
                Text(e.text)
            }
        }
    }
}
