package com.edity.app.shared

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.edity.app.core.Core
import com.edity.app.core.Hosts
import com.edity.app.core.media.shareText
import com.edity.app.design.Glyph
import com.edity.app.design.RoundIconButton
import java.io.File

/** a file made on this phone, under its own name, in the place the system's share sheet may read. Old ones go when the cache is cleared */
fun shareFile(name: String): File {
    val safe = name.map { if (it in "/\\:?%*|\"<>\n\r\t") '-' else it }.joinToString("").trim().take(90).ifEmpty { "edity" }
    return File(File(Core.context.cacheDir, "share").apply { mkdirs() }, safe)
}

/** the system's share sheet for files made with [shareFile]: send them on, or keep them in Drive or Files */
fun Context.share(files: List<File>, type: String, title: String? = null) {
    val uris = files.map { FileProvider.getUriForFile(this, "$packageName.files", it) }
    val send = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0]) else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
    send.setType(type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    send.clipData = ClipData.newUri(contentResolver, title, uris[0]).apply { uris.drop(1).forEach { addItem(ClipData.Item(it)) } }
    if (title != null) send.putExtra(Intent.EXTRA_TITLE, title)
    runCatching { startActivity(Intent.createChooser(send, title)) }
}

fun Context.share(file: File, type: String, title: String? = null) = share(listOf(file), type, title)

/** the public address of a page of the website, to send to somebody */
fun siteLink(path: String) = Hosts.web + path

/** Sends a page on through the phone's own share sheet: the round button in the bar of a page, or at the foot of a post. [path] starts with "/" */
@Composable
fun ShareLink(path: String, title: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    RoundIconButton("แชร์", { context.shareText(siteLink(path), title) }, modifier, glyph = Glyph.Share)
}
