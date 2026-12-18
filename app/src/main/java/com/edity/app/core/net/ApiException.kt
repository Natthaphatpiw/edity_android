package com.edity.app.core.net

import kotlinx.serialization.json.JsonObject

/** A call that did not work. [message] is Thai and may be shown as it is; [code] is the server's reason when it gave one (MOBILE_API 1.4) */
class ApiException(
    val status: Int, override val message: String, val code: String? = null, /** the job that does this already, when the server names it */ val id: String? = null,
    /** everything the server said with it: a 409 brings the newer project along */
    val answer: JsonObject? = null,
) : Exception(message) {
    /** no network, or the server did not answer */
    val offline get() = status == 0
    val needsSignIn get() = status == 401
    /** no credits left for AI work: open the credits screen */
    val needsCredits get() = status == 402 && (code == "credits" || code == null)
    /** the free plan does not include this, or its limit is reached */
    val needsPlan get() = code == "plan"
    /** the creator profile has to be published first */
    val needsProfile get() = code == "profile"
    /** the AI is switched off for this account */
    val suspended get() = code == "suspended"
    /** The server no longer has an answer that was paid for. Doing the step again costs credits again, so the person decides */
    val expired get() = code == "expired"
}
