package com.edity.app.start

import androidx.compose.runtime.Composable
import com.edity.app.core.net.Api
import com.edity.app.core.state.resource
import com.edity.app.core.store.Store
import kotlinx.serialization.Serializable

/** free credits a new account gets. The server says how many; null until it has */
@Composable
fun signupBonus(): Int? = resource("signup bonus", start = Known.bonus) {
    Api.get<Status>("/v1/ai/status").also { Known.bonus = it }
}.data?.credits?.signupBonus?.toInt()?.takeIf { it > 0 }

private object Known { var bonus by Store.json<Status>("ai.bonus") }

@Serializable
private data class Status(val credits: Credits? = null) {
    @Serializable
    data class Credits(val signupBonus: Double? = null)
}
