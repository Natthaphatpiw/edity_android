package com.edity.app.make.cut

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.AppConfig
import com.edity.app.core.generated.TierTypicalCredits
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.store.Store
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

/** what the server's AI can do now, and what typical work costs in credits */
@Serializable
data class AiStatus(
    val configured: Boolean = false,
    val queue: Boolean = false,
    val queueMaxBytes: Double = 600_000.0,
    /** calls may name their step, and a request can go on after the app was closed */
    val resume: Boolean = false,
    val images: Pictures = Pictures(),
    val credits: Credits? = null,
) {
    @Serializable
    data class Pictures(val search: Boolean = true, val gemini: Boolean = false, val openai: Boolean = false)
    @Serializable
    data class Credits(val signupBonus: Double = 0.0, val proDiscountPct: Double = 0.0, val typical: Typical = Typical())
    @Serializable
    data class Typical(
        val clip: Double = 0.0, val clipWithReference: Double = 0.0, val revise: Double = 0.0, val image: Double = 0.0, val template: Double = 0.0,
        val tiers: Map<String, TierTypicalCredits>? = null, val pictures: PerFile? = null, val overlays: PerFile? = null,
    )
    @Serializable
    data class PerFile(val base: Double = 0.0, val each: Double = 0.0, val max: Double = 0.0) {
        fun credits(n: Int) = if (each <= 0 || n <= 0) 0 else max(1, (base + each * n).roundToInt())
    }
}

object Ai {
    private var kept by Store.json<AiStatus>("make.ai")
    private var readAt = 0L
    var status: AiStatus? by mutableStateOf(kept)
        private set

    val typical get() = status?.credits?.typical
    val bonus get() = status?.credits?.signupBonus?.toInt()?.takeIf { it > 0 }

    /** asks the server at most every five minutes; [again] asks now */
    suspend fun load(again: Boolean = false) {
        if (!again && status != null && System.currentTimeMillis() - readAt < 300_000) return
        status = Api.get<AiStatus>("/v1/ai/status").also { kept = it }
        readAt = System.currentTimeMillis()
    }

    /** one id for all AI calls of one piece of work: one line in the credit history */
    fun newRun() = "run_" + UUID.randomUUID().toString().replace("-", "").take(20)
}

/** the account works with AI without paying credits */
val Session.freeAi get() = user?.status == "trial"

/** whether credits and packs can be bought in this app now (the stores have rules about it) */
internal val sellsHere get() = AppConfig.now.features.let { it.payments && it.digitalSales }
