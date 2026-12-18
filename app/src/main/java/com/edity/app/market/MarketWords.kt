package com.edity.app.market

import androidx.compose.ui.unit.coerceAtLeast
import androidx.core.net.toUri
import com.edity.app.core.format.baht
import com.edity.app.core.format.dateTime
import com.edity.app.core.format.number
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlatformStat
import com.edity.app.market.order.path
import com.edity.app.safety.removed
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

// Sentences the market says about a job, an order and a creator, the same on every screen.

/** "บิวตี้" of "บิวตี้/สกินแคร์": the first word of a category, for a chip */
fun shortCategory(id: String) = Labels.marketCategories[id].orEmpty().substringBefore('/')

val ShortCategories = Labels.marketCategories.keys.map { it to shortCategory(it) }

/** ad rights in plain words */
fun adRights(days: Double?) = when (val d = (days ?: 0.0).toInt()) {
    0 -> "ไม่รวมสิทธิ์ยิงแอด"
    365 -> "ยิงแอดได้ 1 ปี"
    else -> "ยิงแอดได้ $d วัน"
}

/** the choices a brand has, in days */
val AdRightsDays = listOf(0 to "ไม่ยิงแอด", 30 to "30 วัน", 90 to "90 วัน", 365 to "1 ปี")

object Wish {
    const val Evergreen = "คลิปใช้ได้นาน"
    const val EvergreenSub = "ไม่พูดวันที่หรือโปรที่มีวันหมด คลิปจะไม่ตกรุ่น"
    const val ThreeHooks = "ขอช่วงเปิดคลิป 3 แบบ"
    const val ThreeHooksSub = "เนื้อคลิปเดียวกัน เปิดต่างกัน 3 แบบ เอาไปลองยิงแอดดูว่าแบบไหนคนดูต่อ"
}

val JobPost.isOpen get() = status == "open" && !removed

/** a product swap or a post on commission has no fee to show */
val JobPost.pay
    get() = when {
        budgetMax <= 0 -> "ไม่มีค่าจ้างเป็นเงิน"
        budgetMin <= 0 || budgetMin == budgetMax -> baht(budgetMax)
        else -> "${baht(budgetMin)}–${number(budgetMax)}"
    }

/** the brand asked for the work within 48 hours of posting */
val JobPost.isRush: Boolean
    get() {
        val end = dateTime(due) ?: return false
        val posted = dateTime(createdAt) ?: return false
        return isOpen && ChronoUnit.DAYS.between(posted.toLocalDate(), end.toLocalDate()) <= 2
    }

val JobPost.brief get() = WrittenBrief(smartBrief)

/** an address someone else typed opens only when it is a web address */
fun safeLink(s: String?) = s?.trim()?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }

/** "tiktok.com/@shop/video/…" */
fun shortLink(url: String): String {
    val u = url.toUri()
    val path = u.path.orEmpty().trimEnd('/')
    return u.host.orEmpty().removePrefix("www.") + if (path.length > 28) path.take(28) + "…" else path
}

/** the channel an employer looks at first: the one with the most followers */
val List<PlatformStat>.top get() = maxByOrNull { it.followers }

/** The structured part of a brief, kept by the server as a plain object on a job post or a campaign */
class WrittenBrief(private val from: Map<String, JsonElement>?) {
    val product = text("product")
    val sellingPoints = list("sellingPoints")
    val bannedClaims = list("bannedClaims")
    val mustShow = text("mustShow")
    val extra = text("extra")
    val seconds = (from?.get("lengthSec") as? JsonPrimitive)?.doubleOrNull?.roundToInt()?.coerceAtLeast(0) ?: 0
    val isEmpty = product.isEmpty() && sellingPoints.isEmpty() && bannedClaims.isEmpty() && mustShow.isEmpty() && seconds == 0 && extra.isEmpty()

    private fun JsonElement.words() = (this as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
    private fun text(key: String) = from?.get(key)?.words().orEmpty()
    private fun list(key: String) = (from?.get(key) as? JsonArray)?.map { it.words() }?.filter { it.isNotEmpty() }.orEmpty()

    /** the brief as words for the AI that cuts the clip (MOBILE_API 4.10) */
    fun forAi(goal: String?, body: String) = listOf(
        if (product.isEmpty()) "" else "สินค้า: $product",
        if (sellingPoints.isEmpty()) "" else "จุดขายที่ต้องเน้น: ${sellingPoints.joinToString(", ")}",
        if (mustShow.isEmpty()) "" else "ต้องเห็นในคลิป: $mustShow",
        if (bannedClaims.isEmpty()) "" else "ห้ามใช้คำหรือคำอ้างเหล่านี้ในข้อความบนจอ: ${bannedClaims.joinToString(", ")}",
        if (seconds == 0) "" else "ความยาวประมาณ $seconds วินาที",
        if (goal == "affiliate") "ปิดท้ายชวนกดตะกร้า" else "",
        if (goal == "ugc_ads") "ใช้ยิงแอด เปิดเรื่องให้แรงใน 3 วินาทีแรก" else "",
        extra.ifEmpty { body.trim().take(600) },
    ).filter { it.isNotEmpty() }.joinToString("\n")
}
