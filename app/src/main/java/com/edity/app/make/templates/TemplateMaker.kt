package com.edity.app.make.templates

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.TemplateSpec
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.AiRun
import com.edity.app.make.cut.AiStage
import com.edity.app.make.cut.HeldTool
import com.edity.app.make.cut.ToolShelf
import com.edity.app.make.cut.at
import com.edity.app.make.cut.read
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.cut.wire
import com.edity.app.make.cut.words
import com.edity.app.nav.Nav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import java.io.File

/** A template being made from a sentence. One for the app: what the AI drew up stays when the screen is left or the app is closed */
internal object TemplateMaker {
    enum class Busy { Making, Opening, Publishing, Keeping }

    val ideas = listOf("รีวิวลิป 3 เฉด สายน่ารัก จังหวะเร็ว จบด้วยชวนกดตะกร้า", "พาเที่ยวคาเฟ่ 1 ร้าน เปิดด้วยหน้าร้าน ปิดด้วยเมนูเด็ด", "ก่อน-หลังใช้สกินแคร์ 7 วัน เน้นผลลัพธ์", "แกะกล่องแกดเจ็ต โชว์ 3 ฟีเจอร์ ราคาตอนท้าย")

    /** what comes back for the first idea, by the second each shot starts */
    val sample = listOf(
        Triple("0:00", "ฮุก ยิ้มถือลิปทั้ง 3 แท่ง", "“3 สีนี้ ทาแล้วหน้าสว่าง”"), Triple("0:02", "สวอชสีที่ 1 บนแขน", "ชื่อสีและราคา"), Triple("0:04", "สวอชสีที่ 2", "ชื่อสี"),
        Triple("0:06", "สวอชสีที่ 3", "ชื่อสี"), Triple("0:09", "ทาจริง เทียบ 3 สี", "“ชอบสีไหน คอมเมนต์เลย”"), Triple("0:12", "ชี้ตะกร้า", "“กดตะกร้าด้านล่าง”"),
    )

    var idea by mutableStateOf("")
    var aspect by mutableStateOf("9:16")
    var seconds by mutableIntStateOf(20)
    var tweak by mutableStateOf("")
    var title by mutableStateOf("")
    var about by mutableStateOf("")
    var premium by mutableStateOf(false)
    var spec by mutableStateOf<TemplateSpec?>(null)
        private set
    private var doing by mutableStateOf<Busy?>(null)
    val busy get() = if (tool.busy) Busy.Making else doing
    /** a sentence to show by the button: what is missing, or what went wrong */
    var missing by mutableStateOf<String?>(null)
    var error by mutableStateOf<ApiException?>(null)
        private set
    /** counts up when a layout came back */
    var arrived by mutableIntStateOf(0)
        private set

    private val named get() = spec?.let { it.copy(title = title.trim().ifEmpty { it.title }, description = about.trim().ifEmpty { it.description }) }

    /** whether there are words to work with; says what is missing if not */
    fun ready(again: Boolean): Boolean {
        error = null
        missing = if ((if (again) tweak else idea).isNotBlank()) null else if (again) "พิมพ์ว่าอยากปรับตรงไหน" else "พิมพ์ไอเดียเทมเพลตก่อน"
        return missing == null
    }

    /** what a template is asked for; written down, so it can be asked again after the app was closed */
    @Serializable
    data class Ask(val words: String, val aspect: String, val seconds: Int, val base: TemplateSpec? = null)
    val tool = HeldTool("template", Ask.serializer(), work = ::draw)

    /** the layout that is here, until it is published, kept or cleared */
    @Serializable
    private class Made(val spec: TemplateSpec, val idea: String, val aspect: String, val seconds: Int, val title: String, val about: String, val premium: Boolean)
    private const val MADE = "template-made"
    private var home: File? = null

    /** the screen opened: what was laid out before the app was closed is still here, and what was under way goes on */
    suspend fun open() {
        val now = ToolShelf.folder
        if (home != now) {
            // what was typed before signing in comes along; what another account made stays with that account
            if (home != null && home != ToolShelf.folder("guest")) empty()
            home = now
            val m = ToolShelf.read(MADE, Made.serializer(), now)
            if (m != null && home == now && spec == null && !tool.busy) put(m)
        }
        if (tool.open()) tool.ask?.let { a ->
            if (a.base != null) { if (tweak.isEmpty()) tweak = a.words } else if (idea.isEmpty()) {
                idea = a.words
                aspect = a.aspect
                seconds = a.seconds
            }
        }
        try { Ai.load() } catch (_: ApiException) { }
    }

    /** the layout as it is now stays on this phone */
    fun keep() { ToolShelf.write(MADE, Made.serializer(), made() ?: return, home ?: return) }

    private fun made() = spec?.let { Made(it, idea, aspect, seconds, title, about, premium) }

    private fun put(m: Made) {
        idea = m.idea
        aspect = m.aspect
        seconds = m.seconds
        show(m.spec)
        title = m.title
        about = m.about
        premium = m.premium
    }

    /** from the idea, or the layout that is here with a wish */
    fun make(again: Boolean = false) {
        if (busy != null || !ready(again)) return
        tool.begin(Ask((if (again) tweak else idea).trim(), aspect, seconds, if (again) spec else null))
    }

    private suspend fun draw(ask: Ask, run: AiRun) {
        val body = json("prompt" to ask.words, "aspectRatio" to ask.aspect, "seconds" to ask.seconds, "base" to ask.base?.wire())
        show(AiStage.run("template", body, run).at("spec").read<TemplateSpec>()?.takeIf { it.slots.isNotEmpty() } ?: throw ApiException(502, "วางเทมเพลตไม่สำเร็จ ลองอีกครั้ง"))
        tweak = ""
        arrived++
        keep()
    }

    private fun show(s: TemplateSpec) {
        spec = s
        title = s.title
        about = s.description
    }

    /** the layout as a project of empty slots; the project's id */
    suspend fun tryOut(): String? = during(Busy.Opening) { openTemplate(it, it.title, emptyList()) }

    /** the new template's id */
    suspend fun publish(out: Boolean): String? = during(if (out) Busy.Publishing else Busy.Keeping) { s ->
        val cover = withContext(Dispatchers.Default) { specCover(s) }
        // any price above zero makes it premium; what it costs in credits is the server's
        val body = json("spec" to s.wire(), "title" to s.title, "description" to s.description, "price" to if (premium && sellsHere) 1 else 0, "cover" to cover, "publish" to out, "fromAI" to true)
        val id = Api.post<JsonElement>("/v1/templates", body).at("template").at("id").words ?: throw ApiException(502, "เก็บเทมเพลตไม่สำเร็จ ลองอีกครั้ง")
        Changes.tell("templates", "my templates")
        clear()
        id
    }

    private suspend fun during(what: Busy, work: suspend (TemplateSpec) -> String): String? {
        val s = named ?: return null
        if (busy != null) return null
        doing = what
        error = null
        return try { work(s) } catch (e: ApiException) { error = e; null } finally { doing = null }
    }

    /** takes the layout away. It can come back for a moment; only then its file goes too */
    fun clear(nav: Nav) {
        val was = made() ?: return
        val place = home
        val wish = tweak
        empty()
        nav.offerUndo("ล้างเทมเพลตแล้ว", { if (spec == null) { put(was); tweak = wish } }) { if (spec == null && place != null) ToolShelf.drop(MADE, place) }
    }

    private fun clear() {
        home?.let { ToolShelf.drop(MADE, it) }
        empty()
    }

    private fun empty() {
        missing = null
        error = null
        spec = null
        idea = ""
        title = ""
        about = ""
        tweak = ""
        premium = false
    }
}
