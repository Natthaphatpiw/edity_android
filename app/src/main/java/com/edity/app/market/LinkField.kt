package com.edity.app.market

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.edity.app.design.EdityTextField
import com.edity.app.design.LinkButton

/** an address with a paste button; says so when it is not a web address */
@Composable
internal fun LinkField(label: String, link: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, help: String? = null) {
    val context = LocalContext.current
    EdityTextField(
        link, onChange, modifier, label = label, placeholder = "https://", help = help, keyboard = KeyboardType.Uri, ime = ImeAction.Done, maxLength = 400,
        error = if (link.isNotBlank() && !link.isSecureLink) "ลิงก์ต้องขึ้นต้นด้วย https://" else null,
        trailing = { LinkButton("วาง", { context.pasted()?.let { onChange(it.take(400)) } }) },
    )
}

private val Secure = Regex("(?i)https://\\S+\\.\\S+")
internal val String.isSecureLink get() = Secure.matches(trim())

/** what the clipboard holds as text */
internal fun Context.pasted(): String? =
    getSystemService(ClipboardManager::class.java).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
