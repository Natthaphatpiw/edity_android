package com.edity.app.design

import androidx.compose.ui.graphics.Color

/** Every colour of the app (DESIGN.md, "Colour"). Features use these names and never a hex value. */
object Palette {
    val Sky = Color(0xFF86BBF5)
    val Sky2 = Color(0xFFB9D7F9)
    val SkyDeep = Color(0xFF2A66AD)
    val SkyInk = Color(0xFF1F4F87)
    val SkyTint = Color(0xFFE7F0FA)
    val NoteSky = Color(0xFFDCEBFB)

    /** the ground under the cards */
    val Desk = Color(0xFFF2F4F7)
    val Card = Color(0xFFFFFFFF)
    val CardEnd = Color(0xFFF9FAFC)
    val SkyCardEnd = Color(0xFFD6EAFA)

    val N50 = Color(0xFFF6F8FA)
    val N100 = Color(0xFFEFF2F5)
    val N200 = Color(0xFFE1E7ED)
    val N300 = Color(0xFFC7D1DA)
    val N400 = Color(0xFF9AA6B2)
    val Muted = Color(0xFF626C78)
    val Ink2 = Color(0xFF555F6B)
    val N700 = Color(0xFF3A424B)
    val N800 = Color(0xFF262B31)
    val Ink = Color(0xFF16191D)

    /** hairlines inside a card */
    val Line = Color(0xFFE8EDF2)
    /** the dashed edge of a place to put a file */
    val Drop = Color(0xFFB4C0CF)

    /** waiting counts and the last step of deleting, nothing else */
    val Alert = Color(0xFFD9264A)
    val Good = Color(0xFF17734A)
    val GoodTint = Color(0xFFE3F3EA)
    val Bad = Color(0xFFC01D40)
    val BadTint = Color(0xFFFDECEF)
    val Warn = Color(0xFF8A5A0F)
    val WarnTint = Color(0xFFFBF1DC)
    val Star = Color(0xFFB97800)

    /** the handles of the picked clip on the timeline and captions on a video. Never in the interface */
    val Lime = Color(0xFFC2EC4B)

    /** rows of the editor's timeline */
    val TrackText = Color(0xFFF6ECD6)
    val TrackCaption = Color(0xFFE4EED3)
    val TrackSound = Color(0xFFD9E8FA)
    val TrackSticker = Color(0xFFF3E2D3)
    val TrackEffect = Color(0xFFE4DFF6)

    /** behind the first letter of a name, so people in one list can be told apart */
    val AvatarTints = listOf(Color(0xFFCFE3F8), Color(0xFFDFD9F5), Color(0xFFF6E3C8), Color(0xFFD9ECDF), Color(0xFFF6D9E1))

    /** the planner's marks: a job for a brand, and everything else */
    val MarkJob = Color(0xFF6AA9EE)
    val MarkOwn = Color(0xFFA6AFBB)

    /** the light part of a two-tone icon, on white and on ink */
    val DuoSoft = Color(0xFFA6AFBB)
    val DuoSoftOnInk = Color(0xFF8B94A1)

    val Scrim = Color(0x73101418)
    val Shade = Color(0xFF1E2A3C)
}
