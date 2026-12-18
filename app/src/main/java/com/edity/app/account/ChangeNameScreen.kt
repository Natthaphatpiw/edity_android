package com.edity.app.account

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import android.util.Base64
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.media.Picked
import com.edity.app.core.media.pickMedia
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Auth
import com.edity.app.core.session.Session
import com.edity.app.core.state.action
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.PillButton
import com.edity.app.design.Toasts
import com.edity.app.nav.LocalNav
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonNull
import java.io.ByteArrayOutputStream

/** The picture and the name others see. The picture goes on the account as a small square, as on the web */
@Composable
fun ChangeNameScreen() {
    val nav = LocalNav.current
    val now = Session.user?.name.orEmpty()
    var name by rememberSaveable { mutableStateOf(now) }
    var image by rememberSaveable { mutableStateOf(Session.user?.image) }
    var changing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val save = action("save name")
    val ready = name.isNotBlank() && name.trim() != now
    fun send() {
        if (ready) save.run {
            Auth.withSession("POST", "/update-user", json("name" to name.trim()))
            Session.refresh()
            Toasts.show("บันทึกโปรไฟล์แล้ว")
            nav.back()
        }
    }
    fun set(url: String?) = scope.launch {
        changing = true
        try {
            Auth.withSession("POST", "/update-user", json("image" to (url ?: JsonNull)))
            Session.refresh()
            image = url
            Toasts.show(if (url == null) "ลบรูปโปรไฟล์แล้ว" else "เปลี่ยนรูปโปรไฟล์แล้ว")
        } catch (e: ApiException) {
            Toasts.show(e.message)
        } finally {
            changing = false
        }
    }
    val pick = pickMedia(ActivityResultContracts.PickVisualMedia.ImageOnly) { picked ->
        scope.launch {
            val url = picked.firstOrNull()?.let { square(it) }
            if (url == null) Toasts.show("อ่านรูปที่เลือกไม่ได้ ลองรูปอื่น") else set(url)
        }
    }
    FormPage("รูปและชื่อที่แสดง", bottom = { PillButton("บันทึกชื่อ", ::send, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = ready, busy = save.busy) }) {
        EdityCard {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(name.trim().ifEmpty { now }, image, size = 72.dp)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton(if (changing) "กำลังเปลี่ยนรูป" else "เปลี่ยนรูป", pick, kind = ButtonKind.Line, size = ButtonSize.Small, busy = changing)
                    if (!image.isNullOrBlank()) PillButton("ลบรูป", { set(null) }, kind = ButtonKind.Line, size = ButtonSize.Small, enabled = !changing)
                }
            }
        }
        EdityCard { EdityTextField(name, { name = it; save.error = null }, label = "ชื่อที่แสดง", error = save.error?.message, maxLength = 60, ime = ImeAction.Done, onIme = ::send, autofill = ContentType.PersonFullName) }
    }
}

/** the middle of the picture, 256 px square, as a JPEG address */
private suspend fun square(p: Picked): String? = withContext(Dispatchers.IO) {
    val photo = runCatching { p.open().use { BitmapFactory.decodeStream(it) } }.getOrNull() ?: return@withContext null
    val side = 256
    val cut = minOf(photo.width, photo.height)
    val out = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    Canvas(out).drawBitmap(photo, Rect((photo.width - cut) / 2, (photo.height - cut) / 2, (photo.width + cut) / 2, (photo.height + cut) / 2), Rect(0, 0, side, side), android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
    val bytes = ByteArrayOutputStream().also { out.compress(Bitmap.CompressFormat.JPEG, 82, it) }.toByteArray()
    "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
}
