package com.edity.app.make.images

import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.media.Picked
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.editor.Editor
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.AiRun
import com.edity.app.make.cut.AiStage
import com.edity.app.make.cut.HeldTool
import com.edity.app.make.cut.at
import com.edity.app.make.cut.flag
import com.edity.app.make.cut.read
import com.edity.app.make.cut.words
import com.edity.app.make.templates.ratioOf
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/** What is being drawn and what was drawn. One for the app: a picture that was paid for lands on the shelf even when its screen was left or the app was closed */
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

    val picture get() = all.firstOrNull { it.id == shown } ?: all.firstOrNull()
    val busy get() = tool.busy
    val can get() = Ai.status?.images
    /** neither AI is set up on the server */
    val closed get() = Ai.status != null && can?.gemini != true && can?.openai != true
    val cost get() = Ai.typical?.image?.takeIf { it > 0 }?.whole

    /** the screen opened: the account's shelf, and what was under way when the app was closed goes on */
    suspend fun open() {
        load()
        tool.open()
        try { Ai.load() } catch (_: ApiException) { }
        if (can?.gemini != true && can?.openai == true) maker = "openai"
    }

    private suspend fun load() {
        val id = Session.user?.id ?: GUEST
        val before = owner
        if (before != id) {
            owner = id
            // what was brought in before signing in comes along; another account starts with its own shelf
            val carried = if (before == GUEST) all else emptyList()
            if (carried.isEmpty()) {
                picked = emptySet()
                shown = null
                clearErrors()
            }
            keep(carried + ImageShelf.load(id))
            if (carried.isNotEmpty()) ImageShelf.save(emptyList(), GUEST)
        }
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

    /** what a picture is asked for; written down, so it can be asked again after the app was closed. [from] is the one that is changed */
    @Serializable
    data class Ask(val work: Work, val words: String, val style: String, val aspect: String, val maker: String, val look: String, val from: String? = null)
    val tool = HeldTool("picture", Ask.serializer(), work = ::make)

    fun go() {
        if (busy || !ready()) return
        val words = when (work) { Work.Draw -> prompt; Work.Edit -> change; Work.Find -> search }.trim()
        val from = if (work == Work.Edit) picture ?: return else null
        // a change keeps the look of the picture it starts from; a photo has none of its own
        tool.begin(Ask(work, words, from?.takeIf { it.drawn }?.style ?: style, from?.aspect ?: aspect, maker, look, from?.id))
    }

    private suspend fun make(ask: Ask, run: AiRun) {
        load()
        val id = "img_" + run.id.removePrefix("run_")
        // it came back just before the app was closed
        if (all.any { it.id == id }) { shown = id; return }
        val found = ask.work == Work.Find
        val body = if (found) json("mode" to "search", "query" to ask.words, "look" to ask.look) else json(
            "mode" to "generate", "provider" to ask.maker, "prompt" to ask.words, "look" to Labels.imageStudioStylesLook[ask.style], "style" to ask.style, "aspect" to ask.aspect, "enhance" to (ask.from == null),
            "source" to ask.from?.let { f -> all.firstOrNull { it.id == f }?.let { PictureWork.source(it.path) } ?: throw ApiException(400, "เปิดรูปที่จะแก้ไม่ได้ ลองรูปอื่น") },
        )
        val made = AiStage.ask("/v1/ai/image", body, run, "image").at("image")
        val raw = withContext(Dispatchers.Default) { runCatching { Base64.decode(made.at("data").words.orEmpty(), Base64.DEFAULT) }.getOrNull() }
        val white = made.at("whiteBackground").flag == true
        val ready = raw?.let { PictureWork.prepare(it, cutout = white) } ?: throw ApiException(502, "ทำภาพไม่สำเร็จ ลองใหม่อีกครั้ง")
        put(ready, id) { file ->
            ShelfPicture(
                id, file, ask.words, made.at("enhancedPrompt").words, if (found) "" else ask.style, ask.aspect, if (found) "library" else ask.maker,
                made.at("transparent").flag == true || white || ask.work == Work.Draw && ask.style in ImageWords.cutouts, ready.width, ready.height, ask.from, made.at("credit").read(),
            )
        }
        if (ask.work == Work.Edit && change.trim() == ask.words) change = ""
    }

    private suspend fun put(ready: PictureWork.Ready, id: String = Editor.newId("img"), make: (file: String) -> ShelfPicture) {
        val new = make("$id.${ready.ext}")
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
            val id = Editor.newId("img")
            put(ready, id) { file -> ShelfPicture(id, file, photo.name.substringBeforeLast('.'), style = "editorial-photo", aspect = shape, maker = "upload", width = ready.width, height = ready.height) }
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
