package com.edity.app.core.session

import android.content.Context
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
