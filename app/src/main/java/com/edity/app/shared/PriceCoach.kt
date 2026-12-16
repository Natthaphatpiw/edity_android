package com.edity.app.shared

import com.edity.app.core.generated.PlatformStat
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import kotlinx.serialization.Serializable

/** A first price by Edity's own formula, free. With `useAi` also a tagline and an introduction, for credits */
@Serializable
data class PriceCoach(val rateCard: Rates = Rates(), val tagline: String? = null, val bio: String? = null) {
    @Serializable
    data class Rates(val organic: Double = 0.0, val ugc: Double = 0.0, val sparkAds30d: Double = 0.0, val threeHooksBundle: Double = 0.0)

    companion object {
        /** said wherever these prices are shown */
        const val Note = "สูตรประเมินของ Edity ไม่ใช่ราคากลางของตลาด ใช้เป็นจุดเริ่มแล้วปรับตามงานจริง"

        suspend fun ask(niche: String, platforms: List<PlatformStat>, style: String = "", useAi: Boolean = false): PriceCoach = Api.post(
            "/v1/ai-tools/bio-coach",
            json("niche" to niche, "followers" to platforms.maxFollowers, "avgViews" to platforms.maxViews, "style" to style, "useAi" to useAi), timeout = 120,
        )
    }
}

val List<PlatformStat>.maxFollowers get() = maxOfOrNull { it.followers } ?: 0.0
val List<PlatformStat>.maxViews get() = maxOfOrNull { it.avgViews } ?: 0.0
