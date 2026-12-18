package com.edity.app.editor.chat

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.store.Store
import com.edity.app.editor.engine.isText
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.EditorPanel
import kotlinx.coroutines.delay
import kotlin.random.Random

/** Which tip fits what is being done. Each is said once, never while the clip plays, and two closed in a row end them for this visit */
@Stable
internal class EditorTips {
    private class Tip(val id: String, val fits: Boolean, val text: String)

    var now by mutableStateOf<String?>(null)
        private set
    private val said = HashSet<String>()
    private var closed = 0
    private val opened = System.currentTimeMillis()
    private var nextAt = opened + 12_000
    private var goesAt = Long.MAX_VALUE
    private var first = false

    suspend fun run(model: EditorModel, chat: EditorChat, exported: () -> Boolean) {
        var changedAt = System.currentTimeMillis()
        var seen = listOf<Any>()
        var clips = model.project.clips.size
        try {
            while (true) {
                delay(if (now == null) 2000 else 300)
                val t = System.currentTimeMillis()
                val n = model.project.clips.size
                if (clips == 0 && n > 0) first = true
                clips = n
                val here = listOf(model.turn, model.time, model.selection)
                val moved = here != seen || model.inGesture || model.panel != EditorPanel.Timeline
                seen = here
                if (moved) changedAt = t
                if (now != null) {
                    // one that nobody closed leaves by itself, at once when the work goes on
                    if (moved || t > goesAt) { now = null; closed = 0 }
                    continue
                }
                if (closed >= 2 || t < nextAt || t - changedAt < 4000 || model.playing || chat.busy || model.panel != EditorPanel.Timeline) continue
                val tip = tips(model, exported()).firstOrNull { it.fits && it.id !in said } ?: continue
                said += tip.id
                if (tip.id == "first-clip") first = false
                now = tip.text
                goesAt = t + 14_000
                nextAt = t + 180_000 + Random.nextLong(60_000)
            }
        } finally {
            now = null
        }
    }

    fun close() {
        closed++
        now = null
    }

    private fun tips(model: EditorModel, exported: Boolean): List<Tip> {
        val n = model.project.clips.size
        // nothing to say about an empty timeline: the card on the picture already says what to do, and a tip would lie over it
        if (n == 0) return emptyList()
        return listOf(
            Tip("first-clip", first, "มีคลิปบนไทม์ไลน์แล้ว ลองกดเล่นดูหนึ่งรอบก่อน จะเห็นว่าช่วงไหนควรตัดออก"),
            Tip("text", model.clip?.isText == true, "เลือกข้อความอยู่ กดที่น้อง Edity แล้วพิมพ์บอกได้ เช่น ให้ใหญ่ขึ้น หรือย้ายมากลางจอ"),
            Tip("export", n > 0 && !exported && System.currentTimeMillis() - opened > 240_000, "ตัดเสร็จเมื่อไหร่ กดส่งออกที่มุมขวาบน จะได้ไฟล์วิดีโอไว้โพสต์"),
            Tip("ask", true, "กดที่น้อง Edity เพื่อพิมพ์สั่งงาน เช่น ตัดช่วงเงียบออกแล้วใส่ซับให้ครบ"),
            Tip("undo", true, "สิ่งที่ให้ AI แก้ กดย้อนกลับได้เสมอ อยากลองแบบไหนสั่งดูก่อนได้"),
            Tip("move", true, "ถ้าน้อง Edity บังงานอยู่ ลากไปวางตรงอื่นได้"),
            Tip("select", n > 1, "เลือกชิ้นบนไทม์ไลน์ก่อนพิมพ์สั่ง น้อง Edity จะรู้ว่าหมายถึงชิ้นไหน"),
        )
    }

    companion object {
        private var kept by Store.flag("editor.tips.off", false)
        /** somebody said they want no tips */
        var off by mutableStateOf(kept)
            private set

        fun turn(off: Boolean) { this.off = off; kept = off }
    }
}
