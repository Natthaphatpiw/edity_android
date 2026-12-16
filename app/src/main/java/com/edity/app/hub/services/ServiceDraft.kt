package com.edity.app.hub.services

import com.edity.app.core.generated.CreatorService
import com.edity.app.core.generated.HubProfile
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.json
import com.edity.app.employer.campaign.name
import com.edity.app.shared.PriceCoach
import java.util.UUID
import kotlinx.serialization.Serializable

/** a service as its form holds it, with the same limits the server checks */
@Serializable
data class ServiceDraft(
    val title: String = "", val cover: String = "", val description: String = "", val category: String = "beauty", val platforms: List<String> = emptyList(),
    val packages: List<Pack> = listOf(empty(0)), val faq: List<Question> = emptyList(),
) {
    /** [key] keeps the fields of a package apart while others come and go */
    @Serializable
    data class Pack(
        val key: String = UUID.randomUUID().toString(), val name: String = "", val description: String = "", val price: Double = 0.0, val days: Double = 7.0, val revisions: Double = 1.0,
        val deliverables: List<String> = listOf(""), val usageRights: String = "",
    ) {
        val priceOk get() = price in 100.0..1_000_000.0
        val lines get() = deliverables.map { it.trim() }.filter { it.isNotEmpty() }
    }

    @Serializable data class Question(val key: String = UUID.randomUUID().toString(), val q: String = "", val a: String = "")

    val titleOk get() = title.trim().length >= 8
    val textOk get() = description.trim().length >= 30

    /** what stops this form from being saved, in the order the fields appear */
    val problems get() = buildList {
        if (!titleOk) add("ชื่อบริการอย่างน้อย 8 ตัวอักษร")
        if (platforms.isEmpty()) add("เลือกช่องทางที่จะลงงานอย่างน้อยหนึ่งที่")
        if (!textOk) add("รายละเอียดบริการอย่างน้อย 30 ตัวอักษร")
        packages.forEachIndexed { i, p ->
            if (!p.priceOk) add("แพ็กเกจ ${i + 1}: ราคา 100 ถึง 1,000,000 บาท")
            if (p.lines.isEmpty()) add("แพ็กเกจ ${i + 1}: บอกว่าลูกค้าได้อะไรอย่างน้อยหนึ่งข้อ")
        }
    }

    fun body(publish: Boolean) = json(
        "title" to title, "category" to category, "platforms" to platforms, "cover" to cover, "description" to description,
        "packages" to packages.map { json("name" to it.name, "description" to it.description, "price" to it.price, "days" to (it.days.takeIf { d -> d > 0 } ?: 7.0), "revisions" to it.revisions, "deliverables" to it.lines, "usageRights" to it.usageRights) },
        "faq" to faq.filter { it.q.isNotBlank() && it.a.isNotBlank() }.map { json("q" to it.q, "a" to it.a) }, "publish" to if (publish) true else null,
    )

    /** three sizes of the same job, priced by Edity's formula from the biggest channel on the profile */
    suspend fun threePacks(p: HubProfile): List<Pack> {
        val r = PriceCoach.ask(Labels.marketCategories[category].orEmpty(), p.creator?.platforms.orEmpty()).rateCard
        val place = platforms.firstOrNull()?.let { Labels.platforms[it] } ?: "ช่องของฉัน"
        return listOf(
            empty(0).copy(price = r.ugc, deliverables = listOf("คลิปแนวตั้ง 1 คลิป ส่งเป็นไฟล์ให้แบรนด์ลงเอง"), usageRights = "ไม่รวม", description = "ได้คลิปไปลงช่องของแบรนด์เอง"),
            empty(1).copy(price = r.organic, deliverables = listOf("คลิปแนวตั้ง 1 คลิป ลงใน $place"), usageRights = "ไม่รวม", description = "รีวิวให้คนดูในช่องของฉันเห็น"),
            empty(2).copy(
                price = r.threeHooksBundle + r.sparkAds30d, days = 10.0, revisions = 2.0, deliverables = listOf("คลิปแนวตั้ง 1 คลิป ลงใน $place", "ช่วงเปิดคลิป 3 แบบให้เลือกใช้"),
                usageRights = "ยิงโฆษณาได้ 30 วัน", description = "สำหรับแบรนด์ที่จะยิงโฆษณาต่อ",
            ),
        )
    }

    companion object {
        fun empty(i: Int) = Pack(name = listOf("เริ่มต้น", "มาตรฐาน", "จัดเต็ม")[i.coerceAtMost(2)])

        /** a new service starts from the profile's first category and channel */
        fun of(s: CreatorService?, p: HubProfile): ServiceDraft {
            if (s == null) return ServiceDraft(category = p.creator?.categories?.firstOrNull() ?: "beauty", platforms = p.creator?.platforms.orEmpty().take(1).map { it.platform })
            return ServiceDraft(
                s.title, s.cover, s.description, s.category, s.platforms,
                s.packages.map { Pack(name = it.name, description = it.description, price = it.price, days = it.days, revisions = it.revisions, deliverables = it.deliverables.ifEmpty { listOf("") }, usageRights = it.usageRights) },
                s.faq.map { Question(q = it.q, a = it.a) },
            )
        }
    }
}
