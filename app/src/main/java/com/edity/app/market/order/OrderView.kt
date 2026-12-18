package com.edity.app.market.order

import androidx.compose.ui.unit.coerceAtLeast
import androidx.core.net.toUri
import com.edity.app.account.legal.termsText
import com.edity.app.core.Hosts
import com.edity.app.core.generated.CreatorProfile
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderDelivery
import com.edity.app.core.generated.PageInfo
import com.edity.app.core.upload.address
import com.edity.app.design.TagTone
import com.edity.app.market.WrittenBrief
import com.edity.app.market.brief
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** One order as the server tells it to one of its two sides. Every action answers with a new one */
@Serializable
data class OrderView(
    val order: Order = Order(),
    /** "buyer" or "creator" */
    val party: String? = null,
    /** a sample creator: the buyer presses both sides' buttons to see how an order runs */
    val actingAsDemoCreator: Boolean = false,
    /** no money is taken for this order */
    val freePay: Boolean = false,
    /** what the buyer pays, baht */
    val payable: Double = 0.0,
    /** what the creator receives, baht */
    val creatorNet: Double = 0.0,
    val creator: CreatorProfile? = null,
    val brief: OrderBrief? = null,
    val contact: OrderContact? = null,
    /** the messages before the ones in [order] */
    val messagesPage: PageInfo? = null,
) {
    val isBuyer get() = party == "buyer"
    val canCreator get() = party == "creator" || actingAsDemoCreator
    /** the person at the other end */
    val other get() = if (isBuyer) order.creatorName else order.buyerName
}

@Serializable
data class OrderBrief(val title: String? = null, val body: String? = null, val goal: String? = null, val evergreen: Boolean? = null, val threeHooks: Boolean? = null, val details: Map<String, JsonElement>? = null) {
    val written get() = WrittenBrief(details)
    val isEmpty get() = body.isNullOrBlank() && written.isEmpty && evergreen != true && threeHooks != true
}

@Serializable
data class OrderContact(val line: String? = null, val phone: String? = null, val email: String? = null)

/** steps from payment to the end. An ad-only clip has no posting step */
val Order.path
    get() = if (needsPost == false) listOf("awaiting_payment", "in_progress", "draft_submitted", "completed")
    else listOf("awaiting_payment", "in_progress", "draft_submitted", "draft_approved", "posted", "completed")

/** where the order stands on [path]; null once it left it (cancelled, disputed, refunded) */
val Order.stage get() = path.indexOf(if (status == "revision_requested") "draft_submitted" else status).takeIf { it >= 0 }

val Order.isLive get() = status !in listOf("completed", "cancelled", "refunded")
val Order.canDispute get() = status in listOf("in_progress", "draft_submitted", "revision_requested", "draft_approved", "posted")

/** the creator owes a TikTok ad code only when the clip is posted on their own channel. An ad-only clip is run from the file itself */
val Order.needsSpark get() = (sparkAdsDays ?: 0.0) > 0 && needsPost != false
val Order.missesSpark get() = needsSpark && sparkCode.isNullOrEmpty()
val Order.missesProject get() = editableHandoff == true && hasProject != true
/** things the brand paid for that have not arrived, in words; empty when nothing is missing */
val Order.owed get() = listOfNotNull(if (missesSpark) "รหัสโฆษณา" else null, if (missesProject) "ไฟล์โปรเจกต์" else null).joinToString("และ")

val Order.draft get() = deliveries.lastOrNull { it.kind == "draft" }
val Order.post get() = deliveries.lastOrNull { it.kind == "post" }
val Order.hasTerms get() = !termsText.isNullOrEmpty()
val Order.waitsForParcel get() = sendsProduct == true && productReceivedAt.isNullOrEmpty()
val Order.revisionsLeft get() = (revisionsAllowed - revisionsUsed).coerceAtLeast(0.0)
/** the short number people read to each other */
val Order.shortId get() = id.takeLast(6).uppercase()

val Order.tone
    get() = when (status) {
        "awaiting_payment" -> TagTone.Warn
        "completed" -> TagTone.Good
        "cancelled", "refunded" -> TagTone.Plain
        "disputed" -> TagTone.Bad
        else -> TagTone.Sky
    }

/** a draft sent through the review room, where comments are pinned to moments */
val OrderDelivery.reviewToken get() = if (link.startsWith("/review/")) link.removePrefix("/review/") else null

private val OrderDelivery.address get() = Hosts.absolute(link).toUri()
val OrderDelivery.isStored get() = link.startsWith("/v1/") || address.host.orEmpty().let { it.endsWith(".blob.vercel-storage.com") || it == Hosts.api.toUri().host }
/** a clip kept by Edity plays in the app; everything else is a link */
val OrderDelivery.isClip get() = isStored && address.lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase() in listOf("mp4", "mov", "webm", "m4v")
