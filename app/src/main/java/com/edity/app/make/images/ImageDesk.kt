package com.edity.app.make.images

import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.media.Picked
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.editor.Editor
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.at
import com.edity.app.make.cut.flag
import com.edity.app.make.cut.quietly
import com.edity.app.make.cut.read
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.cut.words
import com.edity.app.make.templates.ratioOf
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement

/** What is being drawn and what was drawn. One for the app: a picture that was paid for lands on the shelf even when its screen was left */
internal object ImageDesk {
    enum class Work { Draw, Edit, Find }

    var work by mutableStateOf(Work.Draw)
    var prompt by mutableStateOf("")
    var change by mutableStateOf("")
    var search by mutableStateOf("")
    var style by mutableStateOf("mood-scene")
    var aspect by mutableStateOf("1:1")
    var maker by mutableStateOf("gemini")
    var look by mutableStateOf("realistic")
    var all by mutableStateOf<List<ShelfPicture>>(emptyList())
        private set
    /** the one that is shown large */
    var shown by mutableStateOf<String?>(null)
    /** ticked to go into a clip */
    var picked by mutableStateOf<Set<String>>(emptySet())
        private set
    /** when the running work began, and which it is */
    var started by mutableStateOf<Long?>(null)
        private set
    var doing by mutableStateOf(Work.Draw)
        private set
    /** what is missing, as a sentence */
    var missing by mutableStateOf<String?>(null)
    var error by mutableStateOf<ApiException?>(null)
        private set
    var kept by mutableStateOf(true)
        private set
    /** counts up when a new picture lies on the shelf */
    var arrived by mutableIntStateOf(0)
        private set

    /** counts up when a picture asks for the form: to be changed, or drawn again from its words */
    var called by mutableIntStateOf(0)
        private set

    private const val GUEST = "guest"
    private var owner: String? = null
    private var job: Job? = null

    val picture get() = all.firstOrNull { it.id == shown } ?: all.firstOrNull()
    val busy get() = started != null
    val can get() = Ai.status?.images
    /** neither AI is set up on the server */
    val closed get() = Ai.status != null && can?.gemini != true && can?.openai != true
    val cost get() = Ai.typical?.image?.takeIf { it > 0 }?.whole

    suspend fun open() {
        val id = Session.user?.id ?: GUEST
        val before = owner
        if (before != id) {
            owner = id
            // what was brought in before signing in comes along; another account starts with its own shelf
            val carried = if (before == GUEST) all else emptyList()
            if (carried.isEmpty()) {
                stop()
                picked = emptySet()
                shown = null
                clearErrors()
            }
            keep(carried + ImageShelf.load(id))
            if (carried.isNotEmpty()) ImageShelf.save(emptyList(), GUEST)
        }
        quietly { Ai.load() }
        if (can?.gemini != true && can?.openai == true) maker = "openai"
    }

    fun clearErrors() {
        missing = null
        error = null
    }

    /** whether there are words to work with; says what is missing if not */
    fun ready(): Boolean {
        clearErrors()
        missing = when (work) {
            Work.Draw -> "พิมพ์อธิบายภาพที่อยากได้ก่อน เช่น หยดเซรั่มบนกระจกใส".takeIf { prompt.isBlank() }
            Work.Edit -> "บอกก่อนว่าอยากแก้ภาพตรงไหน เช่น เปลี่ยนพื้นหลังเป็นสีขาว".takeIf { change.isBlank() }
            Work.Find -> "พิมพ์ก่อนว่าอยากได้ภาพอะไร เช่น ขวดน้ำหอมสีชมพู".takeIf { search.isBlank() }
        }
        return missing == null
    }

    fun go() {
        if (busy || !ready()) return
        val what = work
        val words = when (what) { Work.Draw -> prompt; Work.Edit -> change; Work.Find -> search }.trim()
        val from = if (what == Work.Edit) picture ?: return else null
        // a change keeps the look of the picture it starts from; a photo has none of its own
        val style = from?.takeIf { it.drawn }?.style ?: style
        val aspect = from?.aspect ?: aspect
        val maker = maker
        doing = what
        started = System.currentTimeMillis()
        job = Core.scope.launch {
            try {
                open()
                val body = if (what == Work.Find) json("mode" to "search", "query" to words, "look" to look) else json(
                    "mode" to "generate", "provider" to maker, "prompt" to words, "look" to Labels.imageStudioStylesLook[style], "style" to style, "aspect" to aspect, "enhance" to (from == null),
                    "source" to from?.let { PictureWork.source(it.path) ?: throw ApiException(400, "เปิดรูปนี้ไม่ได้ ลองรูปอื่น") },
                )
                val made = Api.post<JsonElement>("/v1/ai/image", body, timeout = 180).at("image")
                val raw = withContext(Dispatchers.Default) { runCatching { Base64.decode(made.at("data").words.orEmpty(), Base64.DEFAULT) }.getOrNull() }
                val white = made.at("whiteBackground").flag == true
                val ready = raw?.let { PictureWork.prepare(it, cutout = white) } ?: throw ApiException(502, "ทำภาพไม่สำเร็จ ลองใหม่อีกครั้ง")
                put(ready) { id, file ->
                    ShelfPicture(
                        id, file, words, made.at("enhancedPrompt").words, if (what == Work.Find) "" else style, aspect, if (what == Work.Find) "library" else maker,
                        made.at("transparent").flag == true || white || what == Work.Draw && style in ImageWords.cutouts, ready.width, ready.height, from?.id, made.at("credit").read(),
                    )
                }
                if (what == Work.Edit) change = ""
                quietly { Session.refresh() }
            } catch (e: ApiException) {
                error = when {
                    e.needsSignIn -> ApiException(e.status, "เข้าสู่ระบบก่อนสร้างภาพด้วย AI", e.code)
                    e.needsCredits -> ApiException(e.status, if (sellsHere) "เครดิตไม่พอสำหรับสร้างภาพ เติมเครดิตแล้วสร้างต่อได้ทันที" else "เครดิตไม่พอสำหรับสร้างภาพ", e.code)
                    else -> e
                }
            } finally {
                started = null
            }
        }
    }

    fun stop() {
        job?.cancel()
        started = null
    }

    private suspend fun put(ready: PictureWork.Ready, make: (id: String, file: String) -> ShelfPicture) {
        val id = Editor.newId("img")
        val new = make(id, "$id.${ready.ext}")
        withContext(Dispatchers.IO) { runCatching { new.path.writeBytes(ready.data) } }.onFailure { throw ApiException(400, "เก็บภาพไม่สำเร็จ พื้นที่ในเครื่องอาจเต็ม") }
        keep(listOf(new) + all)
        shown = id
        picked = picked.filterTo(HashSet()) { p -> all.any { it.id == p } } + id
        arrived++
    }

    private suspend fun keep(pictures: List<ShelfPicture>) {
        val (list, ok) = ImageShelf.save(pictures, owner ?: GUEST)
        all = list
        kept = ok
    }

    /** the person's own photo, to be changed or used as it is */
    suspend fun bring(photo: Picked) {
        clearErrors()
        try {
            val raw = withContext(Dispatchers.IO) { runCatching { photo.open().use { it.readBytes() } }.getOrNull() }
            val ready = raw?.let { PictureWork.prepare(it, cutout = false) } ?: throw ApiException(400, "เปิดรูปนี้ไม่ได้ ลองรูปอื่น")
            val ratio = ready.width.toFloat() / ready.height
            val shape = ImageWords.shapes.minBy { abs(ratioOf(it.key) - ratio) }.key
            put(ready) { id, file -> ShelfPicture(id, file, photo.name.substringBeforeLast('.'), style = "editorial-photo", aspect = shape, maker = "upload", width = ready.width, height = ready.height) }
            work = Work.Edit
        } catch (e: ApiException) {
            error = e
        }
    }

    suspend fun remove(p: ShelfPicture) {
        ImageShelf.drop(p)
        picked = picked - p.id
        if (shown == p.id) shown = null
        keep(all.filter { it.id != p.id })
        if (all.isEmpty() && work == Work.Edit) work = Work.Draw
    }

    fun flip(id: String) { picked = if (id in picked) picked - id else picked + id }

    /** the picture that is shown, to be changed with words */
    fun changeShown() {
        work = Work.Edit
        clearErrors()
        called++
    }

    fun reuse(p: ShelfPicture) {
        work = Work.Draw
        called++
        prompt = p.prompt
        style = p.style
        maker = p.maker
        aspect = p.aspect
    }

    /** what goes into a clip: the ticked pictures, else the one that is shown. The shelf keeps its own files */
    fun files(room: Int): List<Picked> {
        val ticked = all.filter { it.id in picked }.ifEmpty { listOfNotNull(picture) }
        return ticked.take(room.coerceAtLeast(0)).map { p -> Picked.of(p.path, p.type).let { Picked(it.uri, "${p.prompt.take(40)}.${p.path.extension}", it.type, it.size) } }
    }
}
