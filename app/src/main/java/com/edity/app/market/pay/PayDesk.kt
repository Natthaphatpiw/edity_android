package com.edity.app.market.pay

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.Waiting
import com.edity.app.core.generated.PaymentOrder
import com.edity.app.core.media.Picked
import com.edity.app.core.media.smallJpeg
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Action
import com.edity.app.core.state.Changes
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.Uploads
import com.edity.app.market.order.post
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

/** work by a person on an order is not what the stores call digital goods; everything else here is */
internal fun isDigital(kind: String) = kind !in listOf("order", "campaign", "ugc_pack")

/** what may look different once something was paid */
private fun told(kind: String) = when (kind) {
    "order" -> listOf("orders")
    "campaign" -> listOf("campaigns", "orders")
    "ugc_pack" -> listOf("packs", "orders")
    "job_featured" -> listOf("jobs")
    "credits", "pro_plan" -> listOf("credits", "plan")
    "employer_pro", "agency_plan" -> listOf("employer plan", "employer")
    "style_pack" -> listOf("packs", "memory")
    else -> listOf("services", "profile")
}

@Serializable internal class Paying(val payment: PaymentOrder = PaymentOrder())

/** One payment from the QR to the receipt. The server decides the price, checks the slip and hands over what was bought */
@Stable
internal class PayDesk(val kind: String, private val itemId: String, scope: CoroutineScope) {
    var payment by mutableStateOf<PaymentOrder?>(null)
        private set
    val opening = Action(scope)
    val sending = Action(scope)
    private var said = false

    init { open() }

    fun open() = opening.run { take(Api.post<Paying>("/v1/payments/checkout", json("kind" to kind, "itemId" to itemId)).payment) }

    fun send(slip: Picked) = sending.run {
        val p = payment ?: return@run
        val photo = smallJpeg(slip, 2000, 85) ?: throw ApiException(400, "เปิดรูปสลิปไม่ได้ ลองแนบใหม่")
        val url = Uploads.send(photo, "slip.jpg", "image/jpeg", UploadFor.Doc)
        take(Api.post<Paying>("/v1/payments/${p.id}/slip", json("slipUrl" to url), timeout = 60).payment)
    }

    /** a server for trying the app: counts as paid */
    fun pretend() = sending.run { payment?.let { take(Api.post<Paying>("/v1/payments/${it.id}/test").payment) } }

    /** asks every 8 seconds while a person checks the slip */
    suspend fun watch() {
        while (payment?.status == "review") {
            delay(8_000)
            val p = payment ?: return
            try { take(Api.get<Paying>("/v1/payments/${p.id}").payment) } catch (_: ApiException) { }
        }
    }

    private suspend fun take(p: PaymentOrder) {
        payment = p
        if (p.status != "paid" || said) return
        said = true
        Changes.tell(*told(kind).toTypedArray())
        try { Session.refresh() } catch (_: ApiException) { }
        Waiting.refresh(now = true)
    }
}
