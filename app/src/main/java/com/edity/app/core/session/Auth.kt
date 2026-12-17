package com.edity.app.core.session

import com.edity.app.core.Hosts
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.Http
import com.edity.app.core.net.json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** The sign-in host, /api/auth/… (MOBILE_API 2.2). Errors are [ApiException]s; `code` holds the stable name, e.g. EMAIL_NOT_VERIFIED */
object Auth {
    /** what a code from an email is for */
    enum class Purpose(val key: String) { SignIn("sign-in"), Verify("email-verification"), Reset("forget-password") }

    suspend fun browserProviders(): Set<String> = try {
        val response = call("GET", "/phone/providers").first as? JsonObject
        setOf("google", "apple").filterTo(mutableSetOf()) {
            (response?.get(it) as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull == "true"
        }
    } catch (_: ApiException) { emptySet() }

    suspend fun exchange(code: String, verifier: String) =
        signed(call("POST", "/phone/exchange", json("code" to code, "verifier" to verifier)))

    suspend fun signIn(email: String, password: String) = signed(call("POST", "/sign-in/email", json("email" to email, "password" to password)))

    /** an address that already has an account gets the same answer, on purpose. The code goes out by mail */
    suspend fun signUp(name: String, email: String, password: String) { call("POST", "/sign-up/email", json("name" to name, "email" to email, "password" to password)) }

    suspend fun sendCode(email: String, purpose: Purpose) {
        if (purpose == Purpose.Reset) call("POST", "/email-otp/request-password-reset", json("email" to email))
        else call("POST", "/email-otp/send-verification-otp", json("email" to email, "type" to purpose.key))
    }

    /** the address is proven by the code: one without an account gets one */
    suspend fun signInWithCode(email: String, code: String) = signed(call("POST", "/sign-in/email-otp", json("email" to email, "otp" to code)))

    suspend fun verifyEmail(email: String, code: String) = signed(call("POST", "/email-otp/verify-email", json("email" to email, "otp" to code)))

    /** sets the new password, ends every session, then signs in here */
    suspend fun resetPassword(email: String, code: String, password: String) {
        call("POST", "/email-otp/reset-password", json("email" to email, "otp" to code, "password" to password))
        signIn(email, password)
    }

    suspend fun google(idToken: String, nonce: String?) =
        signed(call("POST", "/sign-in/social", json("provider" to "google", "idToken" to json("token" to idToken, "nonce" to nonce))))

    suspend fun linkGoogle(idToken: String, nonce: String?) {
        withSession("POST", "/link-social", json("provider" to "google", "idToken" to json("token" to idToken, "nonce" to nonce)))
    }

    internal suspend fun sessionAlive(): Boolean = withSession("GET", "/get-session").let { it !is JsonNull }

    internal suspend fun signOut(token: String) { call("POST", "/sign-out", json(), token) }

    /** For the account settings (password, email, devices, connected accounts). Without the second string there is nothing to send: the person has to sign in again once the website supports it */
    suspend fun withSession(method: String, path: String, body: JsonElement? = if (method == "GET") null else json()): JsonElement {
        val token = Session.authToken ?: throw ApiException(401, "เข้าสู่ระบบอีกครั้งเพื่อทำรายการนี้", "SESSION_EXPIRED")
        return call(method, path, body, token).first
    }

    private suspend fun signed(answer: Pair<JsonElement, String?>) {
        val token = (answer.first as? JsonObject)?.get("token")?.jsonPrimitive?.contentOrNull
            ?: throw ApiException(500, "เข้าสู่ระบบไม่สำเร็จ ลองใหม่อีกครั้ง")
        Session.begin(token, answer.second)
    }

    private suspend fun call(method: String, path: String, body: JsonElement? = null, token: String? = null): Pair<JsonElement, String?> {
        val request = Request.Builder().url("${Hosts.auth}/api/auth$path").method(method, body?.toString()?.toRequestBody(Http.Json))
        if (token != null) request.header("Authorization", "Bearer $token")
        val answer = Http.text(request.build())
        val fresh = answer.headers["set-auth-token"]
        val j = runCatching { AppJson.parseToJsonElement(answer.body.ifBlank { "null" }) }.getOrDefault(JsonNull)
        if (!answer.ok) {
            val o = j as? JsonObject
            val said = o?.get("message")?.jsonPrimitive?.contentOrNull?.takeIf { m -> m.any { it in '฀'..'๿' } }
            throw ApiException(answer.status, said ?: if (answer.status == 429) "ลองบ่อยเกินไป รอสักครู่แล้วลองใหม่" else "ทำรายการไม่สำเร็จ ลองใหม่อีกครั้ง", o?.get("code")?.jsonPrimitive?.contentOrNull)
        }
        // an answer to a signed-in call may renew both strings
        if (token != null && fresh != null && Session.authToken == token) Session.hold(fresh.substringBefore('.'), fresh)
        return j to fresh
    }
}
