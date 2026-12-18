package com.edity.app.make.cut

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.editor.media.ProjectShelf
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable

/** Why a request to one of the smaller AI tools stopped, and what can be done about it */
internal enum class ToolStop(val title: String, val line: String, val action: String) {
    /** it cost nothing; the server says why */
    Failed("ทำรายการไม่สำเร็จ", "ครั้งนี้ไม่คิดเครดิต", "ลองอีกครั้ง"),
    Credits("เครดิตไม่พอ", "มีเครดิตแล้วทำต่อได้เลย", "ทำต่อ"),
    /** the server let go of what was paid for: doing it again costs again */
    Expired("งานนี้หมดอายุแล้ว", "ผลจาก AI เก็บไว้ 7 วัน เริ่มใหม่ได้ แต่ต้องใช้เครดิตอีกครั้ง", "เริ่มใหม่"),
    Offline("ติดต่อเซิร์ฟเวอร์ไม่ได้", "งานที่ค้างไว้ยังอยู่ ตรวจอินเทอร์เน็ตแล้วลองใหม่", "ลองอีกครั้ง"),
    SignIn("เข้าสู่ระบบก่อนทำต่อ", "งานที่ค้างไว้ยังอยู่ เข้าสู่ระบบแล้วทำต่อได้", "เข้าสู่ระบบ");

    /** no reason to ask the person: it goes on by itself the next time the tool opens */
    val waits get() = this == Offline || this == SignIn

    companion object {
        fun of(e: ApiException) = when {
            e.expired -> Expired
            e.needsSignIn -> SignIn
            e.needsCredits -> Credits
            e.offline -> Offline
            else -> Failed
        }
    }
}

/** Small files of the AI tools, beside the drafts of the account: requests under way, and answers nobody has used yet */
internal object ToolShelf {
    val folder get() = folder(ProjectShelf.current.key)
    fun folder(key: String) = File(Core.context.filesDir, "drafts/$key/tools")
    /** written and read one after the other, so the last one written is the one that is read */
    private val line = Dispatchers.IO.limitedParallelism(1)
    private fun file(name: String, home: File) = File(home, name.replace('/', '_') + ".json")

    suspend fun <T> read(name: String, of: KSerializer<T>, home: File = folder): T? = withContext(line) { load(file(name, home), of) }
    private fun <T> load(f: File, of: KSerializer<T>): T? = runCatching { Wire.decodeFromString(of, f.readText()) }.getOrNull()

    fun <T> write(name: String, of: KSerializer<T>, value: T, home: File = folder) {
        // what it is now, not what it has become when the disk is ready
        val text = Wire.encodeToString(of, value)
        Core.scope.launch(line) {
            val to = file(name, home)
            val part = File(home, to.name + ".part")
            runCatching { home.mkdirs(); part.writeText(text); if (!part.renameTo(to)) part.delete() }
        }
    }

    fun drop(name: String, home: File = folder) { Core.scope.launch(line) { file(name, home).delete() } }
    /** once everything so far is on the disk */
    suspend fun settled() = withContext(line) { }

    /** what is written down, as text: a file one of them names is still needed */
    suspend fun texts(home: File): List<String> = withContext(line) { files("", home).mapNotNull { runCatching { it.readText() }.getOrNull() } }

    @Serializable private class Request(val run: AiRun.Kept)
    /** what a request was for is gone: it stops, and is not charged */
    suspend fun discard(name: String, home: File = folder) {
        read(name, Request.serializer(), home)?.let { AiStage.letGo(it.run.id) }
        withContext(line) { file(name, home).delete() }
    }

    /** the newest of a kind, by name */
    fun thin(kind: String, most: Int, home: File = folder) {
        Core.scope.launch(line) { files(kind, home).sortedByDescending { it.lastModified() }.drop(most).forEach { it.delete() } }
    }
    private fun files(kind: String, home: File) = home.listFiles { _, n -> n.startsWith(kind) && n.endsWith(".json") }.orEmpty().toList()
    /** the names of a kind nobody has touched for a week */
    suspend fun stale(kind: String, home: File = folder): List<String> = withContext(line) { files(kind, home).filter { System.currentTimeMillis() - it.lastModified() > AiRun.WEEK }.map { it.nameWithoutExtension } }

    private val live = HashSet<HeldTool<*>>()
    internal fun mark(tool: HeldTool<*>, on: Boolean) { if (on) live += tool else live -= tool }
    /** the account changes: what runs for it waits until it is back */
    fun putAside() = live.toList().forEach { it.leave() }
}

/**
 * One of the smaller AI tools: a picture, a template, the openings of a clip. Each request is written down on this phone before it is sent, and
 * goes on under the same run when the tool opens again: what was paid for comes back from the server and is not charged twice.
 * [same] says whether the AI is asked the same thing; where the answer goes may have changed.
 */
@Stable
internal class HeldTool<Ask : Any>(
    private val name: String,
    of: KSerializer<Ask>,
    private val same: (Ask, Ask) -> Boolean = { a, b -> a == b },
    private val work: suspend (Ask, AiRun) -> Unit,
) {
    @Serializable private data class Held<A>(val run: AiRun.Kept, val ask: A, val stopped: ToolStop? = null)
    private val shape = Held.serializer(of)
    private var held by mutableStateOf<Held<Ask>?>(null)

    /** when the work that is under way began */
    var began by mutableStateOf<Long?>(null)
        private set
    var stopped by mutableStateOf<ToolStop?>(null)
        private set
    /** what the server said about a failure */
    var why by mutableStateOf<String?>(null)
        private set
    /** it was asked for before the app was closed */
    var resumed by mutableStateOf(false)
        private set
    /** what is being done now, when there is more than one thing */
    var label by mutableStateOf<String?>(null)

    private var home = ToolShelf.folder
    private var run: AiRun? = null
    private var task: Job? = null

    val busy get() = began != null
    /** what was asked for, while it is worked on and when it stopped */
    val ask get() = held?.ask
    /** the request, when it needs telling: it is from an earlier time */
    val recalled get() = if (resumed) ask else null

    /** A new request. The same question as one that stopped goes on with that one, in case the server has its answer after all */
    fun begin(ask: Ask) {
        settle()
        if (busy) return
        val h = held
        if (h != null && stopped != ToolStop.Expired && !old(h) && same(h.ask, ask)) return go(h.copy(ask = ask))
        h?.let { AiStage.letGo(it.run.id) }
        go(Held(AiRun.Kept(), ask))
    }

    /** The tool was opened: what was under way goes on, what stopped is shown. Says whether there was any */
    suspend fun open(signedIn: Boolean = Session.signedIn): Boolean {
        settle()
        if (!signedIn) return false
        if (held == null) {
            val from = home
            val h = ToolShelf.read(name, shape, from)
            // something else was begun, or somebody else signed in, while it was read
            if (held != null || from != ToolShelf.folder) return held != null
            held = h ?: return false
            stopped = h.stopped
            resumed = true
        }
        val h = held ?: return false
        if (!busy && stopped?.waits != false) go(h, resumed = true)
        return true
    }

    /** The person wants what stopped after all. One that expired is a new request, paid for again */
    fun again() {
        val h = held ?: return
        if (busy) return
        if (stopped == ToolStop.Expired || old(h)) go(Held(AiRun.Kept(), h.ask)) else go(h, resumed)
    }

    /** stops what is under way, or puts away what stopped */
    fun giveUp() {
        run?.dropped = true
        held?.let { AiStage.letGo(it.run.id) }
        ToolShelf.drop(name, home)
        rest()
    }

    /** the place it works for goes away: it waits for the next time */
    fun leave() = rest()

    private fun rest() {
        val t = task
        task = null
        run = null
        held = null
        began = null
        stopped = null
        why = null
        label = null
        resumed = false
        ToolShelf.mark(this, false)
        t?.cancel()
    }

    /** another account is signed in now: it has requests of its own */
    private fun settle() {
        if (home == ToolShelf.folder) return
        leave()
        home = ToolShelf.folder
    }

    /** by its age alone: what it needed may have been asked for under a run of its own */
    private fun old(h: Held<Ask>) = System.currentTimeMillis() - h.run.since > AiRun.WEEK
    private fun save() { held?.let { ToolShelf.write(name, shape, it, home) } }

    private fun go(h: Held<Ask>, resumed: Boolean = false) {
        val mine = AiRun(h.run)
        run = mine
        held = h.copy(stopped = null)
        began = System.currentTimeMillis()
        stopped = null
        why = null
        label = null
        this.resumed = resumed
        mine.changed = {
            if (run === mine) {
                held = held?.copy(run = mine.kept)
                save()
            }
        }
        ToolShelf.mark(this, true)
        task = Core.scope.launch {
            while (true) {
                val start = System.currentTimeMillis()
                try {
                    Ai.load()
                    val keeps = Ai.status?.resume == true
                    // a server that does not know it would do, and charge, all of it again
                    if ((resumed || mine.begun) && !keeps) throw ApiException(0, "ติดต่อเซิร์ฟเวอร์ไม่ได้ ตรวจอินเทอร์เน็ตแล้วลองใหม่")
                    if (old(h)) throw ApiException(410, "ผลงานนี้เก็บไว้ครบ 7 วันแล้ว", "expired")
                    if (keeps && run === mine) {
                        save()
                        ToolShelf.settled()
                    }
                    work(h.ask, mine)
                    if (run !== mine) return@launch
                    ToolShelf.drop(name, home)
                    rest()
                    break
                } catch (e: ApiException) {
                    if (run !== mine) return@launch
                    // the phone cut the line while the app was away: go on as soon as it is back
                    if (e.offline && AppInFront.leftAt >= start) {
                        AppInFront.wait()
                        continue
                    }
                    stop(e)
                    break
                }
            }
            quietly { Session.refresh() }
        }
    }

    private fun stop(e: ApiException) {
        val s = ToolStop.of(e)
        run = null
        task = null
        began = null
        label = null
        ToolShelf.mark(this, false)
        stopped = s
        why = e.message
        held = held?.copy(stopped = s.takeUnless { it.waits })
        // a failure cost nothing and is on screen now: the next visit does not start with it
        if (s == ToolStop.Failed) ToolShelf.drop(name, home) else if (Ai.status?.resume == true || s.waits && held?.run?.jobs?.isNotEmpty() == true) save()
    }
}
