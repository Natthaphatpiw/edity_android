package com.edity.app.make.cut

import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.StyleDNA
import com.edity.app.core.generated.TextRoleStyle
import com.edity.app.core.net.json
import java.util.Locale
import kotlin.math.round
import kotlinx.serialization.json.JsonObject

private val Roles = mapOf("headline" to "หัวเรื่อง", "keyword" to "คำเน้นเด้ง", "product-header" to "ชื่อสินค้า", "caption" to "ซับ", "badge" to "ป้ายโน้ต", "price" to "ป้ายราคา", "cta" to "ชวนกด")
private val Looks = mapOf("photo-cutout" to "ภาพไดคัท", "realistic" to "ภาพจริง", "cartoon" to "การ์ตูน", "painting" to "ภาพวาด", "3d" to "3D", "flat-icon" to "ไอคอน")
private val Frames = setOf("none", "rounded", "outline", "shadow", "torn", "circle", "polaroid")
private val Lively = setOf("letter-pop", "word-pop", "wave", "elastic", "scale-bounce", "stamp", "bounce", "swing", "drop", "glitch-in", "shake-in")

private fun role(r: TextRoleStyle) = Roles[r.role] ?: r.role
private fun one(v: Double) = String.format(Locale.US, "%.1f", v)

/**
 * A style in a few short lines: the cut, the subtitles, the sound, the look.
 * This and [preferences] are copies of `styleHighlights` and `styleToPreferences` in the website's `lib/ai/reference.ts`.
 */
val StyleDNA.highlights: List<String>
    get() {
        val roles = textRoles.orEmpty()
        val entering = roles.firstOrNull { it.animationIn !in setOf("", "none", "fade") }
        val moving = roles.firstOrNull { it.motion !in setOf("", "none") }
        return listOfNotNull(
            "ช็อตละ ~${one(pacing.avgShotSeconds)} วิ",
            Labels.captionMode[captions.mode] ?: captions.mode,
            "เสียงเอฟเฟกต์ ${audio.sfxIntensityPct.whole}%",
            Labels.musicMode[audio.musicMode] ?: audio.musicMode,
            Labels.fontMeta[text.font]?.let { "ฟอนต์ $it" },
            Labels.filterPresets[visual.filterPreset]?.let { "โทน$it" },
            entering?.let { "${role(it)}ขึ้นแบบ${Labels.animationLabels[it.animationIn] ?: it.animationIn}" },
            moving?.let { "${role(it)}${Labels.motionLabels[it.motion].orEmpty()}ตลอด" },
            illustrations?.takeIf { it.used }?.let { "มีภาพประกอบแบบ${Looks[it.look] ?: "ภาพ"}" },
        ).filter { it.isNotBlank() }
    }

/** the preferences the questions would have produced, for a cut that follows this style */
internal fun StyleDNA.preferences(note: String = ""): JsonObject {
    val sfx = audio.sfxIntensityPct
    val fast = pacing.avgShotSeconds < 1.6
    val moves = text.animationIn in Lively || textRoles.orEmpty().any { it.animationIn in Lively }
    val pictures = illustrations
    val lines = buildList {
        add("เลียนแบบสไตล์คลิปตัวอย่างของผู้ใช้: $summary")
        add("ฟอนต์ ${text.font} สีหลัก ${text.primaryColor} สีเน้น ${text.highlightColor} ขอบ ${text.strokeColor}${if (text.backgroundBox) " มีกล่องพื้นหลัง" else ""} แอนิเมชันเข้า ${text.animationIn}")
        add("ซับวางตำแหน่ง ${captions.position} ไม่เกิน ${short(captions.maxWordsPerLine)} คำต่อบรรทัด เน้นคำแบบ: ${captions.emphasisStyle}")
        add("โทนภาพ ${visual.filterPreset} · ซูม ${visual.zoomPunchIns} · ทรานสิชัน ${visual.transitions.joinToString(", ").ifEmpty { "ตัดตรง" }}")
        add("ฮุก: $hook")
        textRoles.orEmpty().forEach { add(line(it)) }
        if (pictures?.used == true) add("ใส่ภาพประกอบด้วย op image แบบ ${pictures.look} กรอบ ${pictures.frame} ${pictures.trigger} (~${pictures.perMinute.whole} ภาพ/นาที ค้าง ${one(pictures.holdSeconds)} วิ วาง ${pictures.placement} เข้าแบบ ${pictures.animationIn}${if (pictures.motion != "none") " แล้ว ${pictures.motion}" else ""})")
        addAll(plannerDirectives)
        avoid.forEach { add("ห้าม: $it") }
        if (note.isNotEmpty()) add("ผู้ใช้สั่งเพิ่ม: $note")
    }
    return JsonObject(
        loudness(Math.round(sfx).toDouble().coerceIn(0.0, 100.0)) + json(
            "summaryForUser" to summary,
            "summaryForPlanner" to lines.joinToString(" | "),
            "captionMode" to captions.mode,
            "textEnergy" to if (!moves && sfx <= 35) "minimal-clean" else if (moves && sfx >= 55) "lively-kinetic" else "balanced-kol",
            "musicMode" to audio.musicMode,
            "pacingStyle" to if (pacing.cutStyle == "jump-tight") (if (fast) "ultra-fast" else "tight-kol") else "natural",
            "pacingTightnessPct" to if (pacing.cutStyle == "natural") (if (pacing.keepsPauses) 15 else 30) else if (fast) 80 else 55,
            "keepFunnyMoments" to pacing.keepsPauses,
            "directives" to lines,
            "illustrations" to pictures?.let {
                json(
                    "use" to it.used,
                    "look" to if (it.look in Labels.imageLooks) it.look else "photo-cutout",
                    "frame" to if (it.frame in Frames) it.frame else "outline",
                    "density" to if (it.perMinute >= 6) "many" else if (it.perMinute >= 2) "some" else "few",
                    "subjects" to it.subjects,
                )
            },
        ),
    )
}

/** how loud the effects are, in the three words the plan reads */
internal fun loudness(pct: Double): JsonObject = json(
    "sfxIntensityPct" to pct,
    "sfxStyle" to if (pct <= 0) "none" else if (pct <= 25) "subtle-smooth" else if (pct <= 55) "balanced-kol" else if (pct <= 80) "fun-energetic" else "extreme-viral",
    "textSfxSync" to if (pct <= 0) "none" else if (pct <= 25) "key-headers" else if (pct <= 60) "important-texts" else "almost-all-texts",
)

private fun line(r: TextRoleStyle): String {
    val bits = listOfNotNull(
        "preset ${r.preset}",
        "animationIn ${r.animationIn}",
        if (r.motion != "none") "motion ${r.motion} (ขยับตลอดตอนอยู่บนจอ)" else null,
        if (r.rotation != 0.0) "เอียง ${if (r.rotationVaries) "สลับ ±" else ""}${r.rotation.whole}°" else null,
        if (r.underline) "ขีดเส้นใต้" else null,
        if (r.arc != 0.0) "โค้ง ${r.arc.whole}°" else null,
        "ตำแหน่ง ${r.position}",
    )
    return "${role(r)}: ${bits.joinToString(" · ")} เช่น \"${r.example}\""
}
