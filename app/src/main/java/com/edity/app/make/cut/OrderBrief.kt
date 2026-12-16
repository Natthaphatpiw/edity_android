package com.edity.app.make.cut

import com.edity.app.core.format.whole
import com.edity.app.core.generated.ScriptData
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** The brief of a hired job, told to the AI as the website tells it (`src/lib/studio/handoff.ts`) */
@Serializable
internal class OrderBrief(val order: Job = Job(), val brief: Brief? = null) {
    @Serializable class Job(val id: String = "", val title: String = "", val deliverables: List<String> = emptyList())
    @Serializable class Brief(val goal: String? = null, val body: String? = null, val details: JsonObject? = null)

    val words: String
        get() = (brief?.told ?: order.deliverables.joinToString("\n")).ifBlank { order.title }

    private val Brief.told: String
        get() {
            fun text(key: String) = details.at(key).words?.trim().orEmpty()
            fun items(key: String) = details.at(key).list.mapNotNull { it.words?.trim()?.ifEmpty { null } }
            return listOfNotNull(
                text("product").ifEmpty { null }?.let { "สินค้า: $it" },
                items("sellingPoints").ifEmpty { null }?.let { "จุดขายที่ต้องเน้น: ${it.joinToString(", ")}" },
                text("mustShow").ifEmpty { null }?.let { "ต้องเห็นในคลิป: $it" },
                items("bannedClaims").ifEmpty { null }?.let { "ห้ามใช้คำหรือคำอ้างเหล่านี้ในข้อความบนจอ: ${it.joinToString(", ")}" },
                details.at("lengthSec").number?.takeIf { it > 0 }?.let { "ความยาวประมาณ ${it.whole} วินาที" },
                when (goal) { "affiliate" -> "ปิดท้ายชวนกดตะกร้า"; "ugc_ads" -> "ใช้ยิงแอด เปิดเรื่องให้แรงใน 3 วินาทีแรก"; else -> null },
                text("extra").ifEmpty { body?.trim()?.take(600) }?.ifEmpty { null },
            ).joinToString("\n")
        }
}

/** a planned script in the same way (`forDesk` in the website's ScriptStudio) */
internal val ScriptData.told: String
    get() = listOfNotNull(
        "สินค้า: $product",
        goal.ifEmpty { null }?.let { "แนวคลิป: $it" },
        hooks.firstOrNull()?.let { "เปิดเรื่องด้วย: \"${it.text}\"" },
        "บทที่พูดในคลิป:\n" + lines.joinToString("\n") { "- ${it.section}: ${it.spoken}" },
        lines.mapNotNull { it.onScreenText?.ifEmpty { null } }.ifEmpty { null }?.let { "ข้อความที่อยากให้ขึ้นจอ: ${it.joinToString(", ")}" },
    ).joinToString("\n").take(2400)
