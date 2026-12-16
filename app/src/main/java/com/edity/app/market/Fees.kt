package com.edity.app.market

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.edity.app.core.format.whole
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import kotlinx.serialization.Serializable

/** Percentages and hours of Safe Pay. The server's numbers win (`GET /v1/market/meta`); the defaults are what it answers today */
@Serializable
data class FeeTable(
    val buyerPct: Double = 5.0,
    val buyerProPct: Double = 2.5,
    val creatorPct: Double = 10.0,
    val creatorProPct: Double = 5.0,
    val byocPct: Double = 2.0,
    val autoApproveHours: Double = 72.0,
    val stylePackPct: Double = 25.0,
    /** an editable project with the clip: what the buyer adds, and the creator's part of it */
    val editableHandoffThb: Double = 300.0,
    val editableHandoffCreatorThb: Double = 200.0,
)

object Fees {
    @Serializable private data class Meta(val fees: FeeTable = FeeTable())

    var now by mutableStateOf(FeeTable())
        private set
    private var asked = false

    suspend fun load() {
        if (asked) return
        asked = true
        try {
            now = Api.get<Meta>("/v1/market/meta").fees
        } catch (_: ApiException) {
            asked = false
        }
    }
}

/** the fees of today, asked for once per start of the app */
@Composable
fun fees(): FeeTable {
    LaunchedEffect(Unit) { Fees.load() }
    return Fees.now
}

/** 5.0 → "5%", 2.5 → "2.5%" */
fun pct(n: Double) = (if (n % 1.0 == 0.0) n.whole else n.toString()) + "%"
