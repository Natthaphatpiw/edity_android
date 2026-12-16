package com.edity.app.make.templates

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Core
import com.edity.app.core.generated.TemplateSpec
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.AiStage
import com.edity.app.make.cut.at
import com.edity.app.make.cut.quietly
import com.edity.app.make.cut.read
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.cut.wire
import com.edity.app.make.cut.words
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement

/** A template being made from a sentence. One for the app: what the AI drew up stays when the screen is left */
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
    var busy by mutableStateOf<Busy?>(null)
        private set
    /** a sentence to show by the button: what is missing, or what went wrong */
    var missing by mutableStateOf<String?>(null)
    var error by mutableStateOf<ApiException?>(null)
        private set
    /** counts up when a layout came back */
    var arrived by mutableIntStateOf(0)
        private set
    private var job: Job? = null

    private val named get() = spec?.let { it.copy(title = title.trim().ifEmpty { it.title }, description = about.trim().ifEmpty { it.description }) }

    /** whether there are words to work with; says what is missing if not */
    fun ready(again: Boolean): Boolean {
        error = null
        missing = if ((if (again) tweak else idea).isNotBlank()) null else if (again) "พิมพ์ว่าอยากปรับตรงไหน" else "พิมพ์ไอเดียเทมเพลตก่อน"
        return missing == null
    }

    /** from the idea, or the layout that is here with a wish */
    fun make(again: Boolean = false) {
        if (busy != null || !ready(again)) return
        busy = Busy.Making
        job = Core.scope.launch {
            try {
                val body = json("prompt" to (if (again) tweak else idea).trim(), "aspectRatio" to aspect, "seconds" to seconds, "base" to if (again) spec?.wire() else null)
                val made = AiStage.run("template", body, Ai.newRun()).at("spec").read<TemplateSpec>()?.takeIf { it.slots.isNotEmpty() } ?: throw ApiException(502, "วางเทมเพลตไม่สำเร็จ ลองอีกครั้ง")
                spec = made
                title = made.title
                about = made.description
                tweak = ""
                arrived++
                quietly { Session.refresh() }
            } catch (e: ApiException) {
                error = e
            } finally {
                busy = null
            }
        }
    }

    fun stop() { job?.cancel(); busy = null }

    /** the layout as a project of empty slots; the project's id */
    suspend fun tryOut(): String? = doing(Busy.Opening) { openTemplate(it, it.title, emptyList()) }

    /** the new template's id */
    suspend fun publish(out: Boolean): String? = doing(if (out) Busy.Publishing else Busy.Keeping) { s ->
        val cover = withContext(Dispatchers.Default) { specCover(s) }
        // any price above zero makes it premium; what it costs in credits is the server's
        val body = json("spec" to s.wire(), "title" to s.title, "description" to s.description, "price" to if (premium && sellsHere) 1 else 0, "cover" to cover, "publish" to out, "fromAI" to true)
        val id = Api.post<JsonElement>("/v1/templates", body).at("template").at("id").words ?: throw ApiException(502, "เก็บเทมเพลตไม่สำเร็จ ลองอีกครั้ง")
        Changes.tell("templates", "my templates")
        clear()
        id
    }

    private suspend fun doing(what: Busy, work: suspend (TemplateSpec) -> String): String? {
        val s = named ?: return null
        if (busy != null) return null
        busy = what
        error = null
        return try { work(s) } catch (e: ApiException) { error = e; null } finally { busy = null }
    }

    private fun clear() {
        spec = null
        idea = ""
        title = ""
        about = ""
        tweak = ""
        premium = false
    }
}
