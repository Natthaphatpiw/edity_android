package com.edity.app.make.cut

import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.StyleProfile
import com.edity.app.core.media.Picked
import kotlinx.serialization.Serializable

/** What a person asks for: the clips and how to cut them. The choices are the ones of the website's studio */
@Serializable
data class CutOrder(
    /** cut like the [reference] clip (or a saved [style]); else Edity thinks of the cut itself */
    val follows: Boolean = false,
    val reference: MediaAsset? = null,
    val style: StyleProfile? = null,
    val clips: List<MediaAsset> = emptyList(),
    /** pictures and second clips Edity may place; `userPrompt` says where */
    val pictures: List<MediaAsset> = emptyList(),
    val extras: List<MediaAsset> = emptyList(),
    val words: String = "",
    val platform: String = "tiktok",
    /** 0 leaves the length to Edity */
    val seconds: Int = 0,
    val vibe: String = "",
    val tier: String = "pro",
    /** the job this clip is for */
    val orderId: String? = null,
) {
    enum class Missing { Reference, Clips }

    val missing get() = if (follows && reference == null && style == null) Missing.Reference else if (clips.isEmpty()) Missing.Clips else null
    val shape get() = if (platform == "lemon8") "3:4" else "9:16"
    val name get() = clips.firstOrNull()?.name?.substringBeforeLast('.')?.takeUnless { it.isBlank() || it.matches(Regex("คลิป \\d+")) } ?: "คลิปใหม่"
    val files get() = listOfNotNull(reference) + clips + pictures + extras

    /** what the AI reads: the note and the options picked on the desk */
    fun prompt(text: String = words.trim()) = listOfNotNull(
        text.ifEmpty { "ตัดต่อคลิปนี้ให้พร้อมโพสต์" },
        if (platform == "lemon8") "แพลตฟอร์ม: Lemon8 (อัตราส่วน 3:4)" else "แพลตฟอร์ม: TikTok / Reels (อัตราส่วน 9:16)",
        if (vibe.isNotEmpty() && !follows) "สไตล์ที่เลือก: $vibe — ${Labels.stylePresets[vibe]}" else null,
        lengthLine,
    ).joinToString("\n")

    private val lengthLine get() = if (seconds > 0) "ความยาวเป้าหมาย: ประมาณ $seconds วินาที" else null

    /** a reference alone asks for nothing more: no questions, straight to a cut in that style */
    val firstPrompt get() = if (follows && words.isBlank()) lengthLine.orEmpty() else prompt()

    companion object {
        const val CLIPS = 6
        const val PICTURES = 6
        const val EXTRAS = 4
        const val NOTE = 300

        val platforms = listOf("tiktok" to "TikTok / Reels", "lemon8" to "Lemon8")
        val lengths = listOf(0 to "อัตโนมัติ", 15 to "15 วิ", 30 to "30 วิ", 60 to "60 วิ")
        val vibes = listOf(
            "" to "ให้ Edity เลือกเอง",
            "kol-review" to "รีวิว KOL มือโปร",
            "beauty-glam" to "บิวตี้คลีน Editorial",
            "teen-fast" to "วัยรุ่นจังหวะสนุก",
            "tiktok-shop" to "ขายของ TikTok Shop",
            "honest-review" to "รีวิวจริงใจ / ลิสต์ข้อ",
            "lemon8-minimal" to "Lemon8 มินิมอล",
        )
        val tiers = listOf("pro" to "ละเอียดระดับโปร", "balanced" to "สมดุล")
        val examples = listOf(
            "ตัดรีวิวเครื่องสำอางสไตล์ KOL มือโปร ขึ้นการ์ดชื่อรุ่นด้านบนและโน้ตสั้นไร้กล่องด้านล่าง",
            "ตัดคลิปบิวตี้/น้ำหอมแบบมินิมอลคลีน แค่ชื่อแบรนด์และรุ่น ไม่ต้องใส่เพลง",
            "ตัดคลิปลิสต์ 5 ของใช้แล้วชอบ ขึ้นรายการรันข้อสะสม 1, 2, 3 ด้านล่าง",
            "ทำคลิปขายของ TikTok Shop ใส่ราคา 290 บาท ปิดท้ายชวนกดตะกร้า",
        )
    }
}

/** where the person wants a picture or an extra clip, null when Edity may choose */
internal val MediaAsset.wish get() = userPrompt?.trim()?.take(CutOrder.NOTE)?.ifEmpty { null }

/** the photo picker hides the real name of a file and gives its number instead: "คลิป 2" says more than "1000004321" */
internal fun Picked.said(called: String, number: Int): String =
    if (!name.substringBeforeLast('.').all(Char::isDigit)) name else if (number > 0) "$called $number" else called
