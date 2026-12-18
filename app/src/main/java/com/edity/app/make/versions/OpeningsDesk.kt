package com.edity.app.make.versions

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.HookPick
import com.edity.app.core.generated.HookPicks
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.editor.Editor
import com.edity.app.make.cut.AiRun
import com.edity.app.make.cut.AiStage
import com.edity.app.make.cut.HeldTool
import com.edity.app.make.cut.ToolShelf
import com.edity.app.make.cut.read
import com.edity.app.make.cut.wire
import java.io.File
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** The openings of one clip. What the AI picked, and takes that were filmed for it, stay on this phone until the clips are made */
@Stable
internal class OpeningsDesk private constructor(private val video: CreatorVideo, private val home: File) {
    @Serializable
    data class Ask(val product: String)
    @Serializable
    data class Pick(val number: Int, val hook: HookPick, val on: Boolean = true) {
        val moves get() = hook.to > hook.from
    }
    /** filmed openings on their way into clips; [One.number] is the one the person sees */
    @Serializable
    data class Takes(val list: List<One>, val bodyFrom: Double, val subs: Boolean) {
        @Serializable
        data class One(val number: Int, val clip: MediaAsset, val from: Double, val to: Double, val headline: String)
    }

    val tool = HeldTool("openings-${video.id}", Ask.serializer(), work = ::choose)
    private val picksFile = "$PICKED${video.id}"
    private val takesFile = "$FILMED${video.id}"
    private val pickList = ListSerializer(Pick.serializer())
    private var opened = false

    /** kept until nothing is left to make of them */
    var picks by mutableStateOf<List<Pick>?>(null)
        private set
    var takes by mutableStateOf<Takes?>(null)
        private set
    var product by mutableStateOf("")

    fun pick(p: List<Pick>?) {
        picks = p
        if (p?.any { it.on } == true) ToolShelf.write(picksFile, pickList, p, home) else ToolShelf.drop(picksFile, home)
    }
    fun change(number: Int, how: (Pick) -> Pick) = pick(picks?.map { if (it.number == number) how(it) else it })

    fun film(t: Takes?) {
        takes = t
        if (t != null) ToolShelf.write(takesFile, Takes.serializer(), t, home) else ToolShelf.drop(takesFile, home)
    }

    /** the page opened: what was here before the app was closed is here again, and what was under way goes on */
    suspend fun open() {
        if (!opened) {
            val p = ToolShelf.read(picksFile, pickList, home)
            val t = ToolShelf.read(takesFile, Takes.serializer(), home)
            if (!opened) {
                opened = true
                if (picks == null) picks = p
                // without their files there is nothing to go on with
                if (takes == null && t != null) { if (t.list.isNotEmpty() && t.list.all { Editor.file(it.clip.id) != null }) takes = t else film(null) }
                tidy()
            }
        }
        if (tool.open() && product.isEmpty()) product = tool.ask?.product.orEmpty()
    }

    /** filmed openings nobody came back for make room after a week */
    private suspend fun tidy() {
        for (name in ToolShelf.stale(FILMED, home)) {
            if (name == takesFile) continue
            val ids = ToolShelf.read(name, Takes.serializer(), home)?.list.orEmpty().map { it.clip.id }
            ToolShelf.drop(name, home)
            Editor.discard(ids.distinct())
        }
    }

    private suspend fun choose(ask: Ask, run: AiRun) {
        val lines = video.captions().ifEmpty {
            tool.label = "กำลังฟังเสียงในคลิป"
            val got = ArrayList<String>()
            try {
                ClipHearing.speech("video-${video.id}", run) { ClipVersions.footage(video, "hear_${video.id}").also { got += it.id } }
            } finally {
                withContext(NonCancellable) { Editor.discard(got) }
            }
        }
        tool.label = "กำลังเลือกช่วงเปิด"
        val body = json("title" to video.title, "product" to ask.product, "durationSec" to video.duration, "lines" to lines.wire())
        val got = AiStage.ask("/v1/ai-tools/hooks", body, run, "hooks").read<HookPicks>()?.picks?.takeIf { it.isNotEmpty() } ?: throw ApiException(502, "เลือกช่วงเปิดไม่สำเร็จ ลองอีกครั้ง")
        pick(got.mapIndexed { i, x -> Pick(i + 1, x) })
    }

    companion object {
        private const val PICKED = "openings-picked-"
        private const val FILMED = "openings-takes-"
        private val all = HashMap<String, OpeningsDesk>()

        /** the same one for as long as the app runs: leaving the page does not stop the AI */
        fun of(v: CreatorVideo): OpeningsDesk {
            val home = ToolShelf.folder
            return all.getOrPut("${home.path}/${v.id}") { OpeningsDesk(v, home) }
        }
    }
}
