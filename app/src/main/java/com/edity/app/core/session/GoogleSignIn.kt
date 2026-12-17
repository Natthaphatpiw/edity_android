package com.edity.app.core.session

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import com.edity.app.core.Hosts
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.NoCredentialException
import com.edity.app.core.AppConfig
import com.edity.app.core.media.activity
import com.edity.app.core.net.ApiException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import java.security.SecureRandom

/**
 * Google's own sheet for choosing an account. It gives a token that says who the person is, and the server checks it.
 * The owner makes two OAuth clients (one "Android" with the app's signing key, one "Web application") and puts the
 * web one's id on the server. Without it [available] is false and no screen shows a Google button.
 */
object GoogleSignIn {
    val available: Boolean get() = clientId != null
    private data class Pending(val provider: String, val state: String, val answer: CompletableDeferred<String?>)
    private var pending: Pending? = null

    private fun encode(data: ByteArray) = Base64.encodeToString(data, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    private fun random() = encode(ByteArray(32).also { SecureRandom().nextBytes(it) })

    fun callback(uri: Uri): Boolean {
        if (uri.scheme != "edity" || uri.host != "oauth" || uri.path !in setOf("/google", "/apple")) return false
        val attempt = pending ?: return true
        if (uri.path == "/" + attempt.provider && uri.getQueryParameter("state") == attempt.state) {
            attempt.answer.complete(uri.getQueryParameter("code")?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{43}")) })
        }
        return true
    }

    fun returnedToApp() { pending?.answer?.complete(null) }

    suspend fun browser(context: Context, provider: String = "google"): Boolean {
        if (provider !in setOf("google", "apple") || pending != null) return false
        val verifier = random()
        val challenge = encode(MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray()))
        val attempt = Pending(provider, random(), CompletableDeferred())
        val uri = (Hosts.auth + "/api/auth/phone/" + provider).toUri().buildUpon()
            .appendQueryParameter("state", attempt.state).appendQueryParameter("challenge", challenge).build()
        pending = attempt
        try {
            // Use the system browser, never a WebView. Android's verified links exclude this path.
            context.activity.startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
            val code = withTimeoutOrNull(300_000) { attempt.answer.await() } ?: return false
            Auth.exchange(code, verifier)
            return true
        } catch (_: android.content.ActivityNotFoundException) {
            throw ApiException(400, "เปิดเบราว์เซอร์ไม่ได้ ลองเข้าสู่ระบบด้วยอีเมล")
        } finally { if (pending === attempt) pending = null }
    }

    private val clientId: String? get() = AppConfig.now.google.webClientId?.takeIf { it.isNotBlank() }

    /** false when the person closed the sheet */
    suspend fun signIn(context: Context): Boolean {
        val (token, nonce) = ask(context) ?: return false
        Auth.google(token, nonce)
        return true
    }

    /** connects Google to the account that is signed in. False when the person closed the sheet */
    suspend fun link(context: Context): Boolean {
        val (token, nonce) = ask(context) ?: return false
        Auth.linkGoogle(token, nonce)
        return true
    }

    private suspend fun ask(context: Context): Pair<String, String>? {
        val id = clientId ?: throw ApiException(400, "ยังเข้าสู่ระบบด้วย Google ไม่ได้ตอนนี้ ใช้อีเมลแทนก่อน")
        val nonce = Base64.encodeToString(ByteArray(32).also(SecureRandom()::nextBytes), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val option = GetSignInWithGoogleOption.Builder(id).setNonce(nonce).build()
        val activity = context.activity
        val credential = try {
            CredentialManager.create(activity).getCredential(activity, GetCredentialRequest(listOf(option))).credential
        } catch (_: GetCredentialCancellationException) {
            return null
        } catch (_: NoCredentialException) {
            throw ApiException(400, "ยังไม่มีบัญชี Google ในเครื่องนี้ เพิ่มบัญชีในการตั้งค่าเครื่อง หรือใช้อีเมลแทน")
        } catch (_: GetCredentialInterruptedException) {
            throw ApiException(400, "การเข้าสู่ระบบหยุดกลางทาง ลองใหม่อีกครั้ง")
        } catch (_: GetCredentialException) {
            throw ApiException(400, "เปิดหน้าเลือกบัญชี Google ไม่ได้ ลองใหม่ หรือใช้อีเมลแทน")
        }
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
            throw ApiException(400, "อ่านข้อมูลจาก Google ไม่ได้ ลองใหม่อีกครั้ง")
        return GoogleIdTokenCredential.createFrom(credential.data).idToken to nonce
    }
}
