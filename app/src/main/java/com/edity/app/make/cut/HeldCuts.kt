package com.edity.app.make.cut

import androidx.compose.runtime.mutableStateMapOf
import com.edity.app.core.Core
import com.edity.app.core.generated.AIJobList
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.editor.Editor
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/** How an unfinished request stands, in one wording for every place that shows it. [action] is the button that goes on with it */
internal enum class HeldState(val title: String, val line: String, val action: String?) {
    Going("AI ทำค้างไว้", "ทำต่อจากเดิมได้ ขั้นที่เสร็จแล้วไม่คิดเครดิตซ้ำ", "ทำต่อ"),
    Ready("AI ทำเสร็จแล้ว", "เหลือแค่ประกอบคลิป เปิดดูได้เลย", "ดูผลงาน"),
    Failed("AI ทำไม่สำเร็จ", "ลองอีกครั้งได้ ขั้นที่เสร็จแล้วไม่คิดเครดิตซ้ำ", "ลองอีกครั้ง"),
    Credits("เครดิตหมดกลางทาง", "เติมเครดิตแล้วทำต่อจากเดิมได้ ขั้นที่เสร็จแล้วไม่คิดซ้ำ", "ทำต่อ"),
    Expired("ผลจาก AI หมดอายุแล้ว", "ผลจาก AI เก็บไว้ 7 วัน ทำต่อได้ แต่ขั้นที่ต้องทำใหม่ใช้เครดิตอีกครั้ง", "เริ่มใหม่"),
    Lost("ไม่พบไฟล์คลิป", "ไฟล์ของคลิปนี้ไม่อยู่ในเครื่องแล้ว จึงทำต่อไม่ได้", null),
    Offline("พักไว้กลางทาง", "งานที่ค้างไว้ยังอยู่ ตรวจอินเทอร์เน็ตแล้วลองใหม่", "ลองอีกครั้ง");

    /** under a project's name: opening it goes on with the work, or shows what happened */
    val inList get() = when (this) {
        Going -> "$title เปิดเพื่อทำต่อ"
        Ready -> "$title เปิดเพื่อดูผลงาน"
        Failed, Credits, Expired -> "$title เปิดเพื่อทำต่อ"
        Lost, Offline -> title
    }
    val bad get() = this == Failed || this == Credits || this == Expired || this == Lost
    /** it goes on by itself; the others wait until the person asks for it */
    val alive get() = this == Going || this == Ready
}

/** A request that is not finished, as it is kept on this phone beside the projects: enough to go on with it after the app was closed */
@Serializable
internal data class HeldCut(
    val run: AiRun.Kept,
    /** what the person typed, and what the AI reads */
    val words: String = "",
    val prompt: String = "",
    val about: String? = null,
    /** everything worked out so far; missing for a small change in the editor, which needs none of it */
    val work: CutWork.Kept? = null,
    /** why it stopped; null while it only waits */
    val stopped: HeldState? = null,
    val why: String = "",
    /** the studio's clip: a change that was asked for, and whether only the video is missing */
    val change: String? = null,
    val rendering: Boolean = false,
    /** a request in the editor's chat */
    val whole: Boolean = false,
    val tier: String = "pro",
    val selection: List<String> = emptyList(),
    val time: Double = 0.0,
) {
    /** what can be said without asking the server */
    val state get() = when {
        run.old && !rendering -> HeldState.Expired
        stopped != null -> stopped
        rendering -> HeldState.Ready
        else -> HeldState.Going
    }

    /** A step it waits for that the server has let go of ended it. The hand-off of a clip costs nothing, so that one does not count */
    fun state(l: AIJobList): HeldState {
        if (state != HeldState.Going) return state
        if (l.nextBefore == null && run.jobs.any { (step, id) -> id.isNotEmpty() && !step.startsWith("upload:") && l.jobs.none { it.id == id } }) return HeldState.Expired
        val last = l.jobs.firstOrNull()
        return if (last?.status == "done" && last.step in LastSteps) HeldState.Ready else HeldState.Going
    }

    /** its clips are still in the app */
    val here get() = work?.files.orEmpty().all { Editor.file(it.id) != null }

}

/** after these the AI has nothing more to do, as a rule */
private val LastSteps = setOf("review", "review:repair", "revise")

/** The unfinished requests of one account: one per project for the editor, and one for the studio's clip */
internal class HeldCuts(private val dir: File) {
    /** slot to how it stands; a project's slot is its id. Compose state: what shows it follows it */
    val states = mutableStateMapOf<String, HeldState>()
    /** written and read one after the other, so the last one written is the one that stays */
    private val line = Dispatchers.IO.limitedParallelism(1)

    init {
        dir.mkdirs()
        files().forEach { f -> read(f)?.let { states[f.nameWithoutExtension] = it.state } }
    }

    private fun files() = dir.listFiles { _, n -> n.endsWith(".json") }.orEmpty()
    private fun file(slot: String) = File(dir, "$slot.json")
    private fun read(f: File) = runCatching { Wire.decodeFromString(HeldCut.serializer(), f.readText()) }.getOrNull()

    suspend fun open(slot: String): HeldCut? = withContext(line) { read(file(slot)) }

    fun save(h: HeldCut, slot: String) {
        if (slot.isBlank() || '/' in slot) return
        states[slot] = h.state
        Core.scope.launch(line) { runCatching { write(h, slot) } }
    }

    internal fun write(h: HeldCut, slot: String) {
        val part = File(dir, "$slot.part")
        part.writeText(Wire.encodeToString(HeldCut.serializer(), h))
        if (!part.renameTo(file(slot))) part.delete()
    }

    fun mark(slot: String, s: HeldState) { states[slot] = s }

    fun drop(slot: String) {
        states.remove(slot)
        Core.scope.launch(line) { file(slot).delete() }
    }

    /** the project goes on under another id */
    suspend fun move(from: String, to: String) {
        val state = states[from] ?: return
        withContext(line) {
            read(file(from))?.let { h -> write(h.copy(run = h.run.copy(projectId = to)), to) }
            file(from).delete()
        }
        states.remove(from)
        states[to] = state
    }

    /** the person does not want it any more: what still runs for it stops using credits */
    suspend fun discard(slot: String) {
        states.remove(slot)
        // read and removed in one go: a new request may take this place at once
        val h = withContext(line) { file(slot).let { f -> read(f).also { f.delete() } } } ?: return
        if (slot == STUDIO) {
            val used = (CutDesk.order.files + Cut.order?.files.orEmpty()).map { it.id }
            Editor.discard(h.work?.files.orEmpty().map { it.id } - used.toSet())
        }
        AiStage.letGo(h.run.id)
    }

    private suspend fun jobs(h: HeldCut) = Api.get<AIJobList>("/v1/ai/jobs", "run" to h.run.id, "limit" to 100)

    /** asks the server how the waiting ones stand */
    suspend fun look() {
        if (!Session.signedIn) return
        for (slot in states.filterValues { it.alive }.keys.toList()) {
            val h = open(slot)?.takeUnless { it.rendering } ?: continue
            val now = try { h.state(jobs(h)) } catch (_: ApiException) { continue }
            if (states[slot]?.alive == true) states[slot] = now
        }
    }

    /** what is written down, as text: a file one of them names is still needed */
    suspend fun texts(): List<String> = withContext(line) { files().mapNotNull { runCatching { it.readText() }.getOrNull() } }

    companion object { const val STUDIO = "studio" }
}
