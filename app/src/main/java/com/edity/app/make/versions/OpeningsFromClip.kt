package com.edity.app.make.versions

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.HookPick
import com.edity.app.core.generated.HookPicks
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.retain
import com.edity.app.design.ButtonSize
import com.edity.app.design.CheckRow
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.editor.Editor
import com.edity.app.make.cut.quietly
import com.edity.app.make.cut.wire
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal const val HOOK_CREDITS = 8

private class Pick(val number: Int, hook: HookPick) {
    var hook by mutableStateOf(hook)
    var on by mutableStateOf(true)
    val moves get() = hook.to > hook.from
}

/** Edity picks three moments or lines of the clip, each version opens with one */
@Composable
internal fun OpeningsFromClip(video: CreatorVideo, job: ClipJob, onBack: () -> Unit, head: @Composable () -> Unit) {
    val state = retain("from clip") { _ -> FromClip() }
    val known = remember(video) { video.captions() }
    val chosen = state.picks.orEmpty().filter { it.on }

    fun choose() = job.run("กำลังเลือกช่วงเปิด") { step ->
        var lines = known.ifEmpty { state.heard.orEmpty() }
        if (lines.isEmpty()) {
            step("กำลังฟังเสียงในคลิป", 0.1f)
            val clip = ClipVersions.footage(video)
            try { lines = speechIn(clip) } finally { withContext(NonCancellable) { Editor.discard(listOf(clip.id)) } }
            state.heard = lines
        }
        step("กำลังเลือกช่วงเปิด", 0.7f)
        val got = Api.post<HookPicks>("/v1/ai-tools/hooks", json("title" to video.title, "product" to state.product.trim(), "durationSec" to video.duration, "lines" to lines.wire()), timeout = 120)
        state.picks = got.picks.mapIndexed { i, x -> Pick(i + 1, x) }
        quietly { Session.refresh() }
    }

    fun build() = job.run("กำลังเตรียมคลิป") { step ->
        val all = chosen
        val clip = ClipVersions.footage(video)
        try {
            // words only: on the editable project, when its footage is here, so titles do not pile up
            val editable = if (all.any { !it.moves }) ClipVersions.editable(video) else null
            val names = all.map { "${video.title} แบบเปิด ${it.number}" }
            ClipVersions.openings(clip, all.map { it.hook }, names, editable).forEachIndexed { i, p ->
                val v = ClipVersions.keep(p, names[i], "แบบเปิด: ${all[i].hook.label}", video) { part, sending ->
                    step(if (sending) "กำลังเก็บแบบที่ ${i + 1}" else "กำลังทำแบบที่ ${i + 1} จาก ${all.size}", (i + part) / all.size)
                }
                state.made += v
                // done: pressing again after a stop only makes what is missing
                all[i].on = false
            }
        } finally {
            withContext(NonCancellable) { Editor.discard(listOf(clip.id)) }
        }
    }

    FormPage("ทำ 3 แบบเปิด", onBack = onBack, bottom = {
        JobNote(job)
        if (!job.busy && video.duration >= 6) when {
            state.picks == null -> PillButton("เลือกช่วงเปิดให้ ใช้ $HOOK_CREDITS เครดิต", ::choose, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            chosen.isNotEmpty() -> PillButton("สร้าง ${chosen.size} คลิป", ::build, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        }
    }) {
        head()
        if (video.duration < 6) return@FormPage Notice("คลิปต้องยาวอย่างน้อย 6 วินาที", tone = NoticeTone.Bad)
        if (state.made.isNotEmpty() && !job.busy) MadeVersions(state.made)
        val picks = state.picks
        if (picks == null) EdityCard {
            Text("Edity เลือกช่วงเด็ดในคลิป 3 ช่วง ย้ายมาเปิดเรื่องก่อนเนื้อเดิม พร้อมซูม ข้อความ และเสียง ได้ 3 คลิปเต็มไปลองยิงแอดว่าแบบไหนคนหยุดดูมากกว่า", color = Palette.N700)
            EdityTextField(state.product, { state.product = it }, Modifier.padding(top = 16.dp), label = "สินค้าหรือเรื่องในคลิป (ไม่บังคับ)", placeholder = "เช่น เซรั่มวิตามินซี", maxLength = 160, enabled = !job.busy, ime = ImeAction.Done)
            if (known.isEmpty()) Text("คลิปนี้ไม่มีซับที่แก้ได้ Edity ต้องฟังเสียงก่อนเลือก จึงใช้เครดิตเพิ่มตามความยาวคลิป", Modifier.padding(top = 12.dp), style = Type.Sm, color = Palette.Ink2)
        }
        else if (chosen.isNotEmpty() || state.made.isEmpty()) {
            picks.forEach { PickCard(it, !job.busy) }
            Text("ขั้นนี้ไม่ใช้เครดิต เรนเดอร์ในเครื่องของคุณแล้วเก็บเข้าคลัง", Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.Ink2)
        }
    }
}

/** what the page knows, kept while it is on the stack */
private class FromClip {
    var product by mutableStateOf("")
    var heard: List<SpokenLine>? = null
    var picks by mutableStateOf<List<Pick>?>(null)
    var made by mutableStateOf<List<CreatorVideo>>(emptyList())
}

@Composable
private fun PickCard(p: Pick, enabled: Boolean) = EdityCard(Modifier.alpha(if (p.on) 1f else 0.6f)) {
    CheckRow(p.hook.label, p.on, { p.on = it }, enabled = enabled)
    NumberText(if (p.moves) "ช่วง ${clock(p.hook.from)} ถึง ${clock(p.hook.to)}" else "เปลี่ยนข้อความเปิด", style = Type.Sm, color = Palette.Ink2)
    Text(p.hook.reason, Modifier.padding(top = 2.dp, bottom = 12.dp), style = Type.Sm, color = Palette.Ink2)
    EdityTextField(p.hook.headline, { p.hook = p.hook.copy(headline = it) }, label = "ข้อความขึ้นจอ", maxLength = 60, enabled = enabled, ime = ImeAction.Done)
}
