package com.edity.app.editor.room

import com.edity.app.core.generated.Clip
import com.edity.app.editor.EditorCatalog

/** What fills the lower half: the timeline, or a tool in its place */
internal enum class EditorPanel { Timeline, Media, Text, Captions, Sound, Filters, Size, Stickers, Effects, Transitions, Overlay, Backdrop, Pictures, Clip, Project, Chat }

/** The pages of a clip's settings, in the website's order */
internal enum class ClipTab(val label: String) {
    Basic("พื้นฐาน"), Text("ข้อความ"), Audio("เสียง"), Speed("ความเร็ว"), Animation("แอนิเมชัน"), Adjust("ปรับสี");

    companion object {
        fun of(c: Clip): List<ClipTab> = when (c.type) {
            "video" -> listOf(Basic, Audio, Speed, Animation, Adjust)
            "image" -> listOf(Basic, Animation, Adjust)
            "text" -> listOf(Text, Animation)
            "audio" -> listOf(Audio, Speed)
            "sticker" -> listOf(Basic, Animation)
            else -> listOf(Basic)
        }
    }
}

/** Where the buttons and captions of each app lie over a 9:16 clip */
internal enum class SafeView(val label: String, private val platform: String, private val surface: String) {
    TikTokShop("TikTok มีตะกร้า", "tiktok", "shop"), TikTok("TikTok โพสต์ปกติ", "tiktok", "organic"), TikTokAds("TikTok โฆษณา", "tiktok", "ads"),
    Reels("Instagram Reels", "reels", "organic"), Shorts("YouTube Shorts", "shorts", "organic");

    val area by lazy { EditorCatalog.safeArea(platform, surface) }
}

/** the shapes of the frame, in the website's order */
internal class FrameShape(val shape: String, val label: String) {
    companion object {
        val all = listOf(
            FrameShape("9:16", "9:16 TikTok / Reels / Shorts"), FrameShape("3:4", "3:4 Lemon8"), FrameShape("1:1", "1:1 โพสต์สี่เหลี่ยม"),
            FrameShape("4:5", "4:5 IG Feed"), FrameShape("16:9", "16:9 YouTube"),
        )
    }
}
