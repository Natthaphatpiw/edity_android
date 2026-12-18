package com.edity.app.employer.campaign

import androidx.compose.ui.unit.coerceAtLeast
import com.edity.app.core.generated.Campaign
import com.edity.app.core.generated.CampaignGoals
import com.edity.app.core.generated.MarketCategorys
import com.edity.app.core.generated.SocialPlatforms
import com.edity.app.core.generated.UgcPackDef
import com.edity.app.core.net.json
import com.edity.app.hub.kit.clips
import com.edity.app.market.Points
import com.edity.app.market.WrittenBrief
import com.edity.app.shared.Check
import kotlinx.serialization.Serializable

/** the fields that can be wrong, and the step of the form each is on */
internal enum class Part(val step: Int) { Product(0), Title(0), Platforms(0), Points(1), Budget(2), Wanted(2), Days(2) }

/** What is wrong in the step in front. A field that was left says so by itself; after the button ([asked]) all of them do */
internal class CampaignSays(private val all: Map<Part, String>, val asked: Boolean) {
    fun check(p: Part): Check = { all[p] }
    /** for what is not a text field */
    fun error(p: Part) = all[p].takeIf { asked }
}

/** What the form holds. A number of 0 is an empty field; [points] and [banned] hold one thing per line */
@Serializable
internal data class CampaignDraft(
    val title: String = "", val goal: String = CampaignGoals.UGC_ADS, val brandName: String = "", val category: String = MarketCategorys.BEAUTY, val platforms: List<String> = listOf(SocialPlatforms.TIKTOK),
    val product: String = "", val points: String = "", val banned: String = "", val mustShow: String = "", val lengthSec: Double = 0.0, val extra: String = "",
    val budget: Double = 0.0, val wanted: Double = 3.0, val days: Double = 7.0,
    val evergreen: Boolean = false, val threeHooks: Boolean = false, val sparkAdsDays: Double = 0.0, val editableHandoff: Boolean = false, val sendsProduct: Boolean = false,
    val agreementText: String = "", val publish: Boolean = true,
) {
    /** the body of POST /campaigns and PATCH /campaigns/:id */
    fun body(vararg more: Pair<String, Any?>) = json(
        "title" to title.trim(), "goal" to goal, "productName" to product.trim(), "category" to category, "platforms" to platforms,
        "brief" to json("product" to product.trim(), "sellingPoints" to linesOf(points), "bannedClaims" to linesOf(banned), "mustShow" to mustShow.trim(), "lengthSec" to lengthSec, "extra" to extra.trim()),
        "budgetPerCreator" to budget, "creatorsWanted" to wanted.coerceAtLeast(1.0), "days" to if (days > 0) days else 7.0,
        "evergreen" to evergreen, "threeHooks" to threeHooks, "sparkAdsDays" to sparkAdsDays, "editableHandoff" to editableHandoff, "sendsProduct" to sendsProduct,
        "agreementText" to agreementText.trim(), "brandName" to brandName.trim().ifEmpty { null }, *more,
    )

    /** what is still wrong; a pack fixes the price and the number of people itself */
    fun problems(most: Double, packed: Boolean): Map<Part, String> = buildMap {
        if (product.trim().length < 2) put(Part.Product, "ใส่ชื่อสินค้า")
        if (title.trim().length < 4) put(Part.Title, "ใส่ชื่อแคมเปญอย่างน้อย 4 ตัวอักษร")
        if (platforms.isEmpty()) put(Part.Platforms, "เลือกอย่างน้อย 1 ช่องทาง")
        if (linesOf(points).isEmpty()) put(Part.Points, "บอกจุดขายอย่างน้อย 1 ข้อ ครีเอเตอร์จะได้รู้ว่าต้องพูดอะไร")
        if (!packed) {
            if (goal != CampaignGoals.BARTER && budget < 300) put(Part.Budget, "ค่าจ้างต่อคนอย่างน้อย 300 บาท")
            if (budget > 1_000_000) put(Part.Budget, "ค่าจ้างต่อคนไม่เกิน 1,000,000 บาท")
            if (wanted < 1) put(Part.Wanted, "ใส่จำนวนอย่างน้อย 1 คน") else if (wanted > most) put(Part.Wanted, "แพ็กเกจของคุณมีครีเอเตอร์ได้ไม่เกิน ${most.toInt()} คนต่อแคมเปญ")
        }
        if (days < 1 || days > 60) put(Part.Days, "ใส่จำนวนวันระหว่าง 1 ถึง 60")
    }

    companion object {
        private val Dash = Regex("^\\s*[-•*]\\s*")

        /** the lines of a box as a list, without the dashes people type before them */
        fun linesOf(s: String) = s.lines().map { it.replace(Dash, "").trim() }.filter { it.isNotEmpty() }.take(20)

        fun new(category: String?, pack: UgcPackDef?, clips: Double?): CampaignDraft {
            val d = CampaignDraft(category = category ?: MarketCategorys.BEAUTY)
            return if (pack == null) d else d.copy(budget = pack.creatorThb, wanted = clips ?: pack.clips, sparkAdsDays = pack.adDays, editableHandoff = pack.editableHandoff)
        }

        fun of(c: Campaign): CampaignDraft {
            val b = WrittenBrief(c.brief)
            return CampaignDraft(
                c.title, c.goal, c.brandName, c.category, c.platforms, b.product.ifEmpty { c.productName }, b.sellingPoints.joinToString("\n"), b.bannedClaims.joinToString("\n"), b.mustShow, b.seconds.toDouble(), b.extra,
                c.budgetPerCreator, c.creatorsWanted, c.days, c.evergreen, c.threeHooks, c.sparkAdsDays, c.editableHandoff, c.sendsProduct, c.agreementText,
            )
        }
    }
}
