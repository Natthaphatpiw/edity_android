package com.edity.app.make.cut

import com.edity.app.core.session.Session
import kotlin.math.max
import kotlin.math.roundToInt

/** what a cut will take, in the website's words and numbers */
class CutCost(private val order: CutOrder) {
    private val t = Ai.typical
    val discount = if (Session.user?.plan == "pro") Ai.status?.credits?.proDiscountPct ?: 0.0 else 0.0

    fun clip(tier: String): Int? {
        val base = t?.tiers?.get(tier)?.let { if (order.follows) it.clipWithReference else it.clip } ?: t?.let { if (order.follows) it.clipWithReference else it.clip } ?: return null
        if (base <= 0) return null
        return if (tier == "pro" && discount > 0) max(1, (base * (1 - discount / 100)).roundToInt()) else base.toInt()
    }

    val pictures = t?.pictures?.credits(order.pictures.size) ?: 0
    val extras = t?.overlays?.credits(order.extras.size) ?: 0
    val total get() = clip(order.tier)?.let { it + pictures + extras }

    /** said at the end of the main button */
    val label get() = if (Session.freeAi) "ไม่หักเครดิต" else total?.let { "ราว $it เครดิต" }
}
