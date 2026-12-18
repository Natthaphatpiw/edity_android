package com.edity.app.editor.room

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.Project
import com.edity.app.design.Toasts
import com.edity.app.editor.Editor
import com.edity.app.editor.cloud.OpenRoom
import com.edity.app.editor.engine.TimeScale
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.clip
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.engine.isMedia
import com.edity.app.editor.engine.length
import com.edity.app.editor.engine.rate
import com.edity.app.editor.media.Filmstrips
import com.edity.app.editor.media.PcmFile
import com.edity.app.editor.media.PcmFiles
import com.edity.app.editor.media.ProjectShelf
import com.edity.app.editor.play.PreviewEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.delay
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.round

/** The open project and everything the editor's parts share. Every change goes through [commit] or a gesture, so every change can be undone and is saved */
@Stable
internal class EditorModel(val scope: CoroutineScope, start: Project) : OpenRoom {
    var project by mutableStateOf(start)
        private set
    var selection by mutableStateOf(emptyList<String>())
        private set
    /** where the playhead stands, s */
    var time by mutableDoubleStateOf(0.0)
        private set
    var playing by mutableStateOf(false)
        private set

    /** dp of the timeline per second */
    var pps by mutableDoubleStateOf(60.0)
    var snapping by mutableStateOf(true)
    /** the main row closes up by itself */
    var magnet by mutableStateOf(true)
    /** a tap on a clip cuts it there */
    var blade by mutableStateOf(false)
    /** several clips are being chosen by tapping */
    var choosing by mutableStateOf(false)
    var panel by mutableStateOf(EditorPanel.Timeline)
    var tab by mutableStateOf(ClipTab.Basic)
    /** the next tap on the picture chooses the colour to key out */
    var picking by mutableStateOf(false)
    var safeView by mutableStateOf<SafeView?>(null)
    var clipboard by mutableStateOf(emptyList<Clip>())

    /** the sound of each file, for its wave */
    var sounds by mutableStateOf(emptyMap<String, PcmFile>())
        private set
    /** asset ids whose file is not on this phone */
    var missing by mutableStateOf(emptySet<String>())
        private set

    /** files on their way into the project, and what was wrong with the ones that stayed out */
    var bringing by mutableIntStateOf(0)
    var refused by mutableStateOf(emptyList<String>())
    /** the sheet for files that are not on this phone */
    var filling by mutableStateOf(false)

    private val past = ArrayDeque<Project>()
    private val future = ArrayDeque<Project>()
    private var steps by mutableIntStateOf(0)
    private var base: Project? = null
    private val asked = HashSet<String>()
    private var saver: Job? = null
    private var trailing: Job? = null
    private var unsaved = false
    /** the last change is not on the phone yet */
    var saving by mutableStateOf(false)
        private set

    val shelf = ProjectShelf.current
    val engine = PreviewEngine()
    val film = Filmstrips(scope)
    /** a small tap in the hand; the room sets it */
    var buzz: () -> Unit = {}
    /** the tools of the room that work on the project for a while */
    val workers = ArrayList<() -> Boolean>()

    init {
        shelf.rooms += this
        engine.onEnd = { if (playing) { time = length; pause() } }
        engine.load(start)
        look()
        scope.coroutineContext.job.invokeOnCompletion { leave() }
    }

    val length get() = project.length
    /** grows with every change and every step back: an equal number means nothing happened in between */
    val turn get() = steps
    /** a finger or a slider is changing something */
    val inGesture get() = base != null
    val canUndo get() = steps >= 0 && past.isNotEmpty()
    val canRedo get() = steps >= 0 && future.isNotEmpty()
    /** the one picked clip */
    val clip: Clip? get() = selection.singleOrNull()?.let(project::clip)
    val picked: List<Clip> get() = selection.toSet().let { s -> project.clips.filter { it.id in s } }

    override fun say(text: String) = Toasts.show(text)

    /** [reveal] brings the playhead onto the clip */
    fun select(ids: List<String>, reveal: Boolean = false) {
        if (ids != selection) {
            selection = ids
            picking = false
            val c = clip
            // the open page of settings belongs to the picked clip
            if (c == null) { if (panel == EditorPanel.Clip) panel = EditorPanel.Timeline } else if (tab !in ClipTab.of(c)) tab = ClipTab.of(c).first()
        }
        if (reveal) clip?.let { if (time < it.start || time >= it.start + it.duration) seek(it.start) }
    }

    // ---- changing

    fun commit(select: List<String>? = null, edit: (Project) -> Project) {
        endGesture()
        val old = project
        val new = edit(old)
        if (new != old) {
            remember(old)
            set(new)
        }
        if (select != null) select(select)
    }

    /** A drag or a slider: everything until [endGesture] is one step of undo */
    fun beginGesture() { if (base == null) base = project }
    val gestureBase get() = base ?: project

    fun live(edit: (Project) -> Project) {
        beginGesture()
        set(edit(project))
    }

    fun endGesture() {
        trailing?.cancel()
        val old = base ?: return
        base = null
        if (old != project) remember(old)
    }

    /** typing or a colour wheel: changes that follow each other closely are one step of undo */
    fun trail(edit: (Project) -> Project) {
        live(edit)
        trailing?.cancel()
        trailing = scope.launch { delay(700); endGesture() }
    }

    fun cancelGesture() {
        val old = base ?: return
        base = null
        set(old)
    }

    fun change(id: String, edit: (Clip) -> Clip) = commit { TimelineOps.change(it, id, edit) }
    fun changeLive(id: String, edit: (Clip) -> Clip) = live { TimelineOps.change(it, id, edit) }

    private fun remember(old: Project) {
        past.addLast(old)
        if (past.size > STEPS) past.removeFirst()
        future.clear()
        steps++
    }

    fun undo() = travel(past, future)
    fun redo() = travel(future, past)
    private fun travel(from: ArrayDeque<Project>, to: ArrayDeque<Project>) {
        endGesture()
        val next = from.removeLastOrNull() ?: return
        to.addLast(project)
        steps++
        select(emptyList())
        // the name is not a step of undo
        set(next.copy(name = project.name))
    }

    fun rename(name: String) {
        val n = name.trim().take(80)
        if (n.isNotEmpty()) set(project.copy(name = n))
    }

    private fun set(p: Project) {
        if (p == project) return
        show(p)
        unsaved = true
        if (worthKeeping) saving = true
        saver?.cancel()
        saver = scope.launch { delay(600); saveNow() }
    }

    private fun show(p: Project) {
        val old = project
        project = p
        if (old.assets != p.assets) look()
        engine.load(p)
        if (time > p.length) seek(p.length)
    }

    // ---- saving

    private val worthKeeping get() = project.clips.isNotEmpty() || project.assets.isNotEmpty() || shelf.line(project.id) != null
    /** false while nothing has been put in: such a project is not kept, so the bar must not say it was saved */
    val kept get() = worthKeeping

    fun saveNow() {
        saver?.cancel()
        if (!unsaved || !worthKeeping) return
        unsaved = false
        val p = project
        Core.scope.launch { shelf.write(p); if (!unsaved) saving = false }
    }

    /** for a screen that reads the project from the phone */
    suspend fun saved() {
        endGesture()
        saver?.cancel()
        unsaved = false
        if (worthKeeping) shelf.write(project)
        saving = false
    }

    /** on the way out the list of projects gets a new picture too */
    private fun leave() {
        shelf.rooms -= this
        endGesture()
        engine.release()
        val p = project
        if (!worthKeeping) return
        Core.scope.launch {
            if (unsaved) shelf.write(p)
            if (p.clips.any { it.isMedia }) runCatching { Editor.picture(p, longSide = 480) }.getOrNull()?.let { shelf.cover(p.id, it) }
        }
    }

    // ---- the same project on another device

    override val id get() = project.id
    override val atWork get() = workers.any { it() }

    override suspend fun writeDown(): Project {
        val p = project
        saver?.cancel()
        if (unsaved && worthKeeping) {
            unsaved = false
            shelf.write(p)
            if (!unsaved) saving = false
        }
        return p
    }

    override fun replace(by: Project, instead: Project): Boolean {
        if (project != instead) return false
        trailing?.cancel()
        base = null
        past.clear()
        future.clear()
        steps++
        show(by)
        select(selection.filter { by.clip(it) != null })
        return true
    }

    override fun goOnAs(id: String, name: String) {
        fun Project.moved() = copy(id = id, name = name)
        base = base?.moved()
        past.replaceAll { it.moved() }
        future.replaceAll { it.moved() }
        set(project.moved())
    }

    // ---- sound and files

    /** finds the files of new assets, brings the ones with an address, and reads their sound */
    private fun look() = project.assets.forEach { a ->
        if (!asked.add(a.id) || a.source == "placeholder") return@forEach
        scope.launch {
            val had = Editor.file(a.id) != null
            if (!Editor.fetch(a)) {
                missing = missing + a.id
                return@launch
            }
            missing = missing - a.id
            if (!had) engine.filesChanged(listOf(a.id))
            if (a.isImage || a.hasAudio == false) return@launch
            val f = withContext(Dispatchers.IO) { PcmFiles.get(a.id)?.also { it.await() } } ?: return@launch
            if (!f.failed) sounds = sounds + (a.id to f)
            engine.load(project)
        }
    }

    /** a file came back under an id the project knows */
    override fun found(assetId: String) {
        val id = assetId
        if (project.asset(id) == null) return
        asked.remove(id)
        missing = missing - id
        engine.filesChanged(listOf(id))
        film.forget(id)
        look()
    }

    // ---- playing

    /** [coarse] while a finger drags: the nearest picture at once */
    fun seek(t: Double, coarse: Boolean = false) {
        val to = TimeScale.round(t).coerceIn(0.0, length)
        if (to == time && coarse) return
        time = to
        engine.seek(to, coarse)
    }

    fun play() {
        if (playing || length <= 0) return
        endGesture()
        if (time > length - 0.05) time = 0.0
        engine.play(time)
        playing = true
        scope.launch {
            while (playing) {
                awaitFrame()
                if (playing) time = engine.now.coerceIn(0.0, length)
            }
        }
    }

    fun pause() {
        if (!playing) return
        playing = false
        engine.pause()
        seek(time)
    }

    fun toggle() = if (playing) pause() else play()

    fun step(frames: Int) {
        pause()
        seek((round(time * project.rate) + frames) / project.rate)
    }

    private companion object { const val STEPS = 120 }
}
