package com.edity.app.make.cut

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CreatorMemory
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.StyleProfile
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.design.Toasts
import com.edity.app.editor.Editor
import com.edity.app.nav.MakeRoute
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The studio's desk: what is being put together before a cut. One for the app, so clips stay where they are while
 * somebody looks elsewhere.
 */
@Stable
object CutDesk {
    var order by mutableStateOf(CutOrder())
        private set
    /** whose words are in the note: a script, a client's brief */
    var from by mutableStateOf("")
        private set
    var memory: CreatorMemory? by mutableStateOf(null)
        private set
    /** what the main button was pressed without */
    var nudge: CutOrder.Missing? by mutableStateOf(null)
        private set
    /** counts up each time the main button was pressed too early */
    var asks by mutableIntStateOf(0)
        private set
    /** files being copied in, by the place they go to */
    private val coming = mutableStateMapOf<String, Int>()
    private var calm: Job? = null

    fun coming(place: String) = coming[place] ?: 0
    fun change(how: CutOrder.() -> CutOrder) { order = order.how() }

    // ---- what comes from elsewhere

    private var incoming: Job? = null
    fun take(from: MakeRoute.Studio) {
        incoming?.cancel()
        if (order.orderId != null) dropNote()
        val account = Session.user?.id
        if (from.reference) change { copy(follows = true) }
        incoming = Core.scope.launch {
            try {
                from.styleId?.let { id ->
                    loadMemory()
                    val style = memory?.styles?.firstOrNull { it.id == id || it.packId == id }
                    change { copy(follows = true) }
                    if (style != null) follow(style)
                }
                from.orderId?.let { id ->
                    val job = Api.get<OrderBrief>("/v1/market/orders/$id", "messages" to 1)
                    if (Session.user?.id != account || job.order.id != id) return@launch
                    note(job.words, "บรีฟงาน \"${job.order.title}\"")
                    change { copy(orderId = job.order.id, follows = from.reference) }
                }
                // the words as they are typed now come before what the planner has kept
                if (from.note != null) note(from.note, "สคริปต์ \"${from.note.lineSequence().first().removePrefix("สินค้า: ")}\"")
                else from.plannerId?.let { id ->
                    val script = Api.get<PlannerData>("/v1/hub/planner").items.firstOrNull { it.id == id }?.scriptData
                    if (script != null) note(script.told, "สคริปต์ \"${script.product}\"")
                }
            } catch (e: ApiException) {
                Toasts.show(e.message)
            }
        }
    }

    /** words from another page: they ask for a cut of Edity's own */
    fun note(words: String, from: String) {
        change { copy(follows = false, words = words) }
        this.from = from
    }

    fun dropNote() {
        from = ""
        change { copy(words = "", orderId = null) }
    }

    // ---- files

    /** copies what was picked into the app, at most [room] of it; [put] gets each file as soon as it is there */
    private fun bring(files: List<Picked>, place: String, called: String, room: Int, full: String, then: (List<MediaAsset>) -> Unit = {}, put: (MediaAsset) -> Unit) {
        val fits = files.take(room.coerceAtLeast(0))
        if (files.size > fits.size) Toasts.show(full)
        if (fits.isEmpty()) return
        coming[place] = coming(place) + fits.size
        Core.scope.launch {
            val new = ArrayList<MediaAsset>()
            var n = when (place) { "clips" -> order.clips.size; "pictures" -> order.pictures.size; "extras" -> order.extras.size; else -> -1 }
            for (f in fits) {
                try {
                    Editor.take(f, name = f.said(called, ++n)).also { new += it }.let(put)
                } catch (e: ApiException) {
                    Toasts.show(e.message)
                } finally {
                    coming[place] = coming(place) - 1
                }
            }
            if (new.isNotEmpty()) then(new)
        }
    }

    fun addClips(files: List<Picked>) =
        bring(files.filter { it.isVideo }, "clips", "คลิป", CutOrder.CLIPS - order.clips.size - coming("clips"), "ใส่ได้สูงสุด ${CutOrder.CLIPS} คลิป") {
            change { copy(clips = clips + it) }
            if (nudge == CutOrder.Missing.Clips) nudge = null
        }

    fun follow(clip: Picked) = bring(listOf(clip).filter { it.isVideo }, "reference", "คลิปตัวอย่าง", 1, "") {
        val old = order.reference
        change { copy(reference = it, style = null) }
        if (nudge == CutOrder.Missing.Reference) nudge = null
        discard(old)
    }

    fun follow(style: StyleProfile?) {
        val old = order.reference
        change { copy(reference = null, style = style) }
        if (style != null && nudge == CutOrder.Missing.Reference) nudge = null
        discard(old)
    }

    /** [then] gets what was really added, so it can be asked where each goes */
    fun addPictures(files: List<Picked>, then: (List<MediaAsset>) -> Unit) =
        bring(files.filter { it.isImage }, "pictures", "รูป", CutOrder.PICTURES - order.pictures.size - coming("pictures"), "ใส่ได้สูงสุด ${CutOrder.PICTURES} รูป", then) { change { copy(pictures = pictures + it) } }

    fun addExtras(files: List<Picked>, then: (List<MediaAsset>) -> Unit) =
        bring(files.filter { it.isVideo }, "extras", "คลิปรอง", CutOrder.EXTRAS - order.extras.size - coming("extras"), "ใส่คลิปเสริมได้สูงสุด ${CutOrder.EXTRAS} คลิป", then) { change { copy(extras = extras + it) } }

    fun remove(file: MediaAsset) {
        change { copy(clips = clips - file, pictures = pictures.filter { it.id != file.id }, extras = extras.filter { it.id != file.id }, reference = reference.takeIf { it?.id != file.id }) }
        discard(file)
    }

    /** where files should go, by id */
    fun place(words: Map<String, String>) {
        fun List<MediaAsset>.told() = map { a -> words[a.id]?.let { a.copy(userPrompt = it.trim()) } ?: a }
        change { copy(pictures = pictures.told(), extras = extras.told()) }
    }

    /** the running cut may still be reading it */
    private fun discard(file: MediaAsset?) {
        if (file == null || Cut.order?.files.orEmpty().any { it.id == file.id }) return
        Core.scope.launch { Editor.discard(listOf(file.id)) }
    }

    // ---- going

    /** false: something is missing, and the page says what */
    fun ready(): Boolean {
        nudge = order.missing
        if (nudge == null) return true
        asks++
        calm?.cancel()
        calm = Core.scope.launch { delay(2400); nudge = null }
        return false
    }

    /** The clips as a plain project for the editor: no AI, no credits, no account. Null when nothing is picked yet */
    suspend fun byHand(): String? {
        val o = order
        if (o.clips.isEmpty()) return null
        val id = Editor.save(Editor.make(o.clips, o.name, o.shape, shelf = o.pictures + o.extras))
        if (!Cut.busy) Cut.reset()
        clear()
        return id
    }

    /** an empty desk for the next clip; how it is cut, where it goes and how fine stay as they were */
    fun clear() {
        order = order.let { CutOrder(follows = it.follows, platform = it.platform, tier = it.tier) }
        from = ""
        nudge = null
    }

    fun forgetAccount() {
        incoming?.cancel()
        calm?.cancel()
        memory = null
        order = CutOrder()
        from = ""
        nudge = null
    }

    // ---- memory

    suspend fun loadMemory() {
        if (!Session.signedIn) { memory = null; return }
        val owner = Session.user?.id ?: return
        val m = Api.get<CreatorMemory>("/v1/me/memory")
        if (Session.user?.id != owner) return
        memory = m
        if (order.style.let { s -> s != null && m.styles.none { it.id == s.id } }) change { copy(style = null) }
    }

    fun useMemory(on: Boolean) {
        val old = memory ?: return
        memory = old.copy(enabled = on)
        if (!on) change { copy(style = null) }
        Core.scope.launch {
            try {
                memory = Api.put("/v1/me/memory/enabled", json("enabled" to on))
                Changes.tell("memory")
            } catch (e: ApiException) {
                memory = old
                Toasts.show(e.message)
            }
        }
    }

    /** a paused memory offers nothing: this cut starts from a blank slate */
    val styles get() = memory?.takeIf { it.enabled }?.styles.orEmpty()
}

/** what Edity noticed in finished clips, in the account page's words */
internal val CreatorMemory.noticed: List<String>
    get() {
        fun top(tally: Map<String, Double>, names: Map<String, String>) = tally.maxByOrNull { it.value }?.let { names[it.key] ?: it.key }
        return listOfNotNull(
            if (habits.edits > 0) "ตัดกับ Edity มาแล้ว ${habits.edits.whole} คลิป" else null,
            habits.avgSfxPct?.let { "เสียงเอฟเฟกต์เฉลี่ย ${it.roundToInt()}%" },
            top(habits.captionModes, Labels.captionMode)?.let { "ซับ: $it" },
            top(habits.musicModes, Labels.musicMode)?.let { "เพลง: $it" },
            top(habits.pacing, Labels.pacing)?.let { "จังหวะ: $it" },
        )
    }
