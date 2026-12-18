package com.edity.app.core.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import kotlinx.coroutines.launch
import java.util.UUID

/** Opens the system's photo picker, which needs no permission. Returns the function that opens it; [onPicked] is not called when nothing was chosen */
@Composable
fun pickMedia(what: ActivityResultContracts.PickVisualMedia.VisualMediaType = ActivityResultContracts.PickVisualMedia.ImageAndVideo, most: Int = 1, onPicked: (List<Picked>) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val done by rememberUpdatedState(onPicked)
    fun take(uris: List<Uri>) { if (uris.isNotEmpty()) scope.launch { done(uris.map { Picked.of(it) }) } }
    val launcher = if (most == 1) forResult(remember { ActivityResultContracts.PickVisualMedia() }) { take(listOfNotNull(it)) }
    else forResult(remember(most) { ActivityResultContracts.PickMultipleVisualMedia(most) }) { take(it) }
    return { launcher.launch(PickVisualMediaRequest(what)) }
}

/** opens the file browser (Drive, Downloads …) for the given types, e.g. "application/pdf", "audio&#47;*" */
@Composable
fun pickFiles(vararg types: String, several: Boolean = false, onPicked: (List<Picked>) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val done by rememberUpdatedState(onPicked)
    fun take(uris: List<Uri>) { if (uris.isNotEmpty()) scope.launch { done(uris.map { Picked.of(it) }) } }
    val launcher = if (several) forResult(remember { ActivityResultContracts.OpenMultipleDocuments() }) { take(it) }
    else forResult(remember { ActivityResultContracts.OpenDocument() }) { take(listOfNotNull(it)) }
    return { launcher.launch(arrayOf(*types)) }
}

/** Any other activity with an answer. (The library activity-compose has this as rememberLauncherForActivityResult; it is not in the offline cache) */
@Composable
fun <I, O> forResult(contract: ActivityResultContract<I, O>, onResult: (O) -> Unit): ActivityResultLauncher<I> {
    val activity = LocalContext.current.activity
    val key = rememberSaveable { UUID.randomUUID().toString() }
    val done by rememberUpdatedState(onResult)
    val box = remember(contract) { LauncherBox<I>(contract) }
    DisposableEffect(activity, key, contract) {
        box.inner = activity.activityResultRegistry.register(key, contract) { done(it) }
        onDispose { box.inner?.unregister() }
    }
    return box
}

private class LauncherBox<I>(private val how: ActivityResultContract<I, *>) : ActivityResultLauncher<I>() {
    var inner: ActivityResultLauncher<I>? = null
    override fun launch(input: I, options: androidx.core.app.ActivityOptionsCompat?) { inner?.launch(input, options) }
    override fun getContract() = how
    override fun unregister() = error("ends with the composable")
}

/** the activity a composable is shown in */
val Context.activity: ComponentActivity
    get() {
        var c = this
        while (c is android.content.ContextWrapper) {
            if (c is ComponentActivity) return c
            c = c.baseContext
        }
        error("not in an activity")
    }

/** opens an address in the browser (or the app that owns it). False when nothing on the phone can */
fun Context.openLink(url: String): Boolean =
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess

/**
 * opens a page in the browser even when another app owns its address: a page that asks for permission has to come
 * back here, and TikTok's own app would keep it
 */
fun Context.openInBrowser(url: String): Boolean {
    val browser = Intent(Intent.ACTION_VIEW, Uri.fromParts("https", "", null)).addCategory(Intent.CATEGORY_BROWSABLE)
    return runCatching { startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply { selector = browser }) }.isSuccess || openLink(url)
}

/** the system's share sheet for a link or a text */
fun Context.shareText(text: String, title: String? = null) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    if (title != null) send.putExtra(Intent.EXTRA_TITLE, title)
    runCatching { startActivity(Intent.createChooser(send, title)) }
}
