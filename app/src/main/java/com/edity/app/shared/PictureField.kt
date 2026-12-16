package com.edity.app.shared

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.media.Picked
import com.edity.app.core.media.pickMedia
import com.edity.app.core.media.smallJpeg
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.action
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.Uploads
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.LinkButton
import com.edity.app.design.NetImage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.Spinner
import com.edity.app.design.press
import com.edity.app.design.raised
import com.edity.app.employer.campaign.name
import com.edity.app.hub.deals.message

/** A picture of a form: pick it, see it at once, get its stored address. It is made smaller before it is sent. Empty means none */
@Composable
fun PictureField(label: String, url: String, onChange: (String) -> Unit, name: String, modifier: Modifier = Modifier, round: Boolean = false, ratio: Float = 4f / 3f) {
    val send = action("picture $name")
    // the form may change while the picture is on its way
    val put by rememberUpdatedState(onChange)
    var local by remember { mutableStateOf<String?>(null) }
    val pick = pickMedia(PickVisualMedia.ImageOnly) { files ->
        val photo = files.first()
        local = photo.uri.toString()
        send.run {
            try { put(sendPicture(photo, if (round) 640 else 1600)) } catch (e: ApiException) { local = null; throw e }
        }
    }
    val has = local != null || url.isNotEmpty()
    val shape = if (round) Corner.pill else Corner.inner
    Column(modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                (if (round) Modifier.size(88.dp) else Modifier.height(104.dp).aspectRatio(ratio)).raised(shape).press(shape, enabled = !send.busy, onClick = pick).semantics { contentDescription = if (has) "เปลี่ยนรูป" else label },
                contentAlignment = Alignment.Center,
            ) {
                if (has) NetImage(local ?: url, Modifier.fillMaxSize()) else Duo(DuoIcon.Image, size = 28.dp)
                if (send.busy) Box(Modifier.fillMaxSize().background(Palette.Card.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) { Spinner() }
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                LinkButton(if (send.busy) "กำลังส่งรูป" else if (has) "เปลี่ยนรูป" else label, pick, enabled = !send.busy)
                if (has && !send.busy) LinkButton("เอาออก", { local = null; onChange("") })
            }
        }
        send.error?.let { Notice(it.message, Modifier.padding(top = 8.dp), NoticeTone.Bad) }
    }
}

/** a JPEG no longer than [side] in the account's picture folder; returns its address */
suspend fun sendPicture(photo: Picked, side: Int = 1600): String {
    val small = smallJpeg(photo, side) ?: throw ApiException(400, "เปิดรูปนี้ไม่ได้ ลองไฟล์อื่น")
    return Uploads.send(small, photo.name.substringBeforeLast('.') + ".jpg", "image/jpeg", UploadFor.Image)
}
