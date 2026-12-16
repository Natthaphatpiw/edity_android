package com.edity.app.employer.campaign

import androidx.compose.runtime.mutableStateMapOf
import com.edity.app.core.format.baht
import com.edity.app.core.generated.Campaign
import com.edity.app.core.generated.CampaignGoals
import com.edity.app.core.generated.CampaignMember
import com.edity.app.market.AdRightsDays
import com.edity.app.market.Fees
import kotlin.math.roundToLong
import kotlinx.serialization.Serializable

/** one campaign with its people, as `GET /v1/employer/campaigns/:id` answers it */
@Serializable
data class CampaignDetail(val campaign: Campaign = Campaign(), val members: List<CampaignMember> = emptyList(), val pack: CampaignPack? = null)

@Serializable
data class CampaignPack(val id: String = "", val packId: String = "", val clipsTotal: Double = 0.0, val clipsUsed: Double = 0.0)

val Campaign.payEach get() = if (budgetPerCreator > 0) "${baht(budgetPerCreator)} ต่อคน" else "แลกสินค้า"
val Campaign.ended get() = status == "completed"
val CampaignMember.isDemo get() = creator?.demo == true
val CampaignMember.name get() = creator?.name ?: "ครีเอเตอร์คนนี้"

/** what the employer pays for one creator, the same sum the server makes */
class CampaignCost(val price: Double, handoff: Boolean, feePct: Double) {
    val project = if (handoff) Fees.now.editableHandoffThb else 0.0
    val fee = ((price + project) * feePct / 100).roundToLong().toDouble()
    val total = price + project + fee
}

/** what each goal means for the person hiring */
internal val GoalHelp = mapOf(
    CampaignGoals.UGC_ADS to "ได้ไฟล์คลิปไปใช้เอง ครีเอเตอร์ไม่ต้องโพสต์ลงช่อง",
    CampaignGoals.ORGANIC to "ครีเอเตอร์โพสต์ลงช่องของตัวเอง แล้วส่งลิงก์โพสต์ให้",
    CampaignGoals.AFFILIATE to "ครีเอเตอร์โพสต์พร้อมปักตะกร้า ค่าคอมมิชชันตั้งใน TikTok Shop เอง",
    CampaignGoals.BARTER to "ให้สินค้าแทนค่าจ้าง จะเพิ่มเงินให้ด้วยก็ได้",
)

internal fun adDaysLabel(days: Double) = AdRightsDays.firstOrNull { it.first == days.toInt() }?.second ?: "${days.toInt()} วัน"

/** what an edit did, said once on the campaign's own screen */
internal object CampaignNews { val said = mutableStateMapOf<String, String>() }
