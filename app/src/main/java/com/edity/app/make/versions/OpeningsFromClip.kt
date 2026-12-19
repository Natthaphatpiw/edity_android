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
import com.edity.app.core.state.retain
import com.edity.app.design.ButtonSize
import com.edity.app.design.CheckRow
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.editor.Editor
import com.edity.app.make.cut.MayClose
import com.edity.app.make.cut.ToolStopped
import com.edity.app.make.cut.ToolWorking
import com.edity.app.nav.LocalNav
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal const val HOOK_CREDITS = 8

/** Edity picks three moments or lines of the clip, each version opens with one */
@Composable
internal fun OpeningsFromClip(video: CreatorVideo, job: ClipJob, desk: OpeningsDesk, onBack: () -> Unit, head: @Composable () -> Unit) {
    val nav = LocalNav.current
    val state = retain("from clip") { _ -> FromClip() }
    val known = remember(video) { video.captions() }
    val chosen = desk.picks.orEmpty().filter { it.on }

    fun choose() = nav.withAccount("เลือกช่วงเปิด") { desk.tool.begin(OpeningsDesk.Ask(desk.product.trim())) }

    fun build() = job.run("กำลังเตรียมคลิป") { step ->
        val all = chosen
        val clip = ClipVersions.footage(video, "body_${video.id}") { step("กำลังโหลดคลิป", it * 0.1f) }
        try {
            // words only: on the editable project, when its footage is here, so titles do not pile up
            val editable = if (all.any { !it.moves }) ClipVersions.editable(video) else null
            val names = all.map { "${video.title} แบบเปิด ${it.number}" }
            ClipVersions.openings(clip, all.map { it.hook }, names, editable).forEachIndexed { i, p ->
                val v = ClipVersions.keep(p, names[i], "แบบเปิด: ${all[i].hook.label}", video) { part, sending ->
                    step(if (sending) "กำลังเก็บแบบที่ ${i + 1}" else "กำลังทำแบบที่ ${i + 1} จาก ${all.size}", 0.1f + 0.9f * (i + part) / all.size)
                }
                state.made += v
                // done: pressing again after a stop only makes what is missing
                desk.change(all[i].number) { it.copy(on = false) }
            }
        } finally {
            withContext(NonCancellable) { Editor.discard(listOf(clip.id)) }
        }
    }

    FormPage("ทำ 3 แบบเปิด", onBack = onBack, bottom = {
        JobNote(job)
        if (desk.tool.busy) {
            MayClose("ช่วงเปิด")
            ToolWorking(desk.tool.label ?: "กำลังเลือกช่วงเปิด", desk.tool.began, desk.tool::giveUp)
        } else if (!job.busy) ToolStopped(desk.tool) { it.product }
        if (!job.busy && !desk.tool.busy && video.duration >= 6) when {
            desk.picks == null -> PillButton("เลือกช่วงเปิดให้ ใช้ $HOOK_CREDITS เครดิต", ::choose, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            chosen.isNotEmpty() -> PillButton("สร้าง ${chosen.size} คลิป", ::build, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        }
    }) {
        head()
        if (video.duration < 6) return@FormPage Notice("คลิปต้องยาวอย่างน้อย 6 วินาที", tone = NoticeTone.Bad)
        if (state.made.isNotEmpty() && !job.busy) MadeVersions(state.made)
        val picks = desk.picks
        if (picks == null) EdityCard {
            Text("Edity เลือกช่วงเด็ดในคลิป 3 ช่วง ย้ายมาเปิดเรื่องก่อนเนื้อเดิม พร้อมซูม ข้อความ และเสียง ได้ 3 คลิปเต็มไปลองยิงแอดว่าแบบไหนคนหยุดดูมากกว่า", color = Palette.N700)
            EdityTextField(desk.product, { desk.product = it }, Modifier.padding(top = 16.dp), label = "สินค้าหรือเรื่องในคลิป (ไม่บังคับ)", placeholder = "เช่น เซรั่มวิตามินซี", maxLength = 160, enabled = !desk.tool.busy, ime = ImeAction.Done)
            if (known.isEmpty()) Text("คลิปนี้ไม่มีซับที่แก้ได้ Edity ต้องฟังเสียงก่อนเลือก จึงใช้เครดิตเพิ่มตามความยาวคลิป", Modifier.padding(top = 12.dp), style = Type.Sm, color = Palette.Ink2)
        }
        else if (chosen.isNotEmpty() || state.made.isEmpty()) {
            picks.forEach { p -> PickCard(p, !job.busy) { desk.change(p.number, it) } }
            Text("ขั้นนี้ไม่ใช้เครดิต เรนเดอร์ในเครื่องของคุณแล้วเก็บเข้าคลัง", Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.Ink2)
            if (state.made.isEmpty()) LinkButton("เลือกช่วงใหม่", { desk.pick(null) }, enabled = !job.busy)
        }
    }
}

/** what the page knows, kept while it is on the stack */
private class FromClip {
    var made by mutableStateOf<List<CreatorVideo>>(emptyList())
}

@Composable
private fun PickCard(p: OpeningsDesk.Pick, enabled: Boolean, onChange: ((OpeningsDesk.Pick) -> OpeningsDesk.Pick) -> Unit) = EdityCard(Modifier.alpha(if (p.on) 1f else 0.6f)) {
    CheckRow(p.hook.label, p.on, { on -> onChange { it.copy(on = on) } }, enabled = enabled)
    NumberText(if (p.moves) "ช่วง ${clock(p.hook.from)} ถึง ${clock(p.hook.to)}" else "เปลี่ยนข้อความเปิด", style = Type.Sm, color = Palette.Ink2)
    Text(p.hook.reason, Modifier.padding(top = 2.dp, bottom = 12.dp), style = Type.Sm, color = Palette.Ink2)
    EdityTextField(p.hook.headline, { words -> onChange { it.copy(hook = it.hook.copy(headline = words)) } }, label = "ข้อความขึ้นจอ", maxLength = 60, enabled = enabled, ime = ImeAction.Done)
}
