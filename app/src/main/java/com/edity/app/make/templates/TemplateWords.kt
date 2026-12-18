package com.edity.app.make.templates

import com.edity.app.core.generated.ClipTemplate
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.TemplateSpec

internal val ShelfOrders = listOf("recommended" to "แนะนำ", "popular" to "ใช้เยอะสุด", "new" to "ใหม่ล่าสุด", "free" to "ฟรี", "paid" to "พรีเมียม")

internal val TemplateSpec.song get() = when (music) {
    "upbeat-pop" -> "อัปบีต ป๊อปสดใส"
    "hype-trap" -> "แทร็ปมันส์"
    "chill-lofi" -> "ชิลโลไฟ"
    "luxury-ambient" -> "หรูหรา นุ่มลึก"
    else -> "ไม่ใส่เพลง"
}
internal val TemplateSpec.look get() = Labels.filterPresets[filterPreset] ?: "ปกติ"
internal val TemplateSpec.seconds get() = slots.sumOf { it.duration }

/** "3:4" → 0.75 */
internal fun ratioOf(aspect: String): Float = aspect.split(":").mapNotNull { it.toFloatOrNull() }.takeIf { it.size == 2 && it[1] > 0 }?.let { it[0] / it[1] } ?: (9f / 16)

/** made by Edity under the name of a sample creator (`cr_…`); what a person publishes carries their account (`usr_…`). isSample in src/lib/templates/mix.ts */
val ClipTemplate.sample get() = source == "community" && !author.id.startsWith("usr_")

/** made by the team itself, which has no page of its own */
val ClipTemplate.byEdity get() = author.handle == "edity"
