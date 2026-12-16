package com.edity.app.gallery

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.media.pickMedia
import com.edity.app.core.session.Session
import com.edity.app.core.state.action
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.Uploads
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.Video
import com.edity.app.design.VideoBar
import com.edity.app.design.rememberVideo
import com.edity.app.nav.LocalNav

/** the parts of core that need a tap to try: the sign-in gate, an upload, signing out */
fun LazyListScope.services() {
    item { EdityCard { Account() } }
    item { EdityCard { Upload() } }
}

@Composable
private fun Account() = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    val nav = LocalNav.current
    CardHead("บัญชี")
    Text(Session.user?.email ?: "ยังไม่ได้เข้าสู่ระบบ")
    PillButton("ขั้นตอนที่ต้องมีบัญชี", { nav.withAccount("ลองขั้นตอนนี้") { Toasts.show("ทำต่อแล้ว") } }, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
    if (Session.signedIn) PillButton("ออกจากระบบ", nav::signOut, Modifier.fillMaxWidth(), kind = ButtonKind.Line)
}

@Composable
private fun Upload() = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    val send = action("upload")
    var progress by remember { mutableFloatStateOf(0f) }
    var url by remember { mutableStateOf("") }
    var clip: String? by remember { mutableStateOf(null) }
    val pick = pickMedia(PickVisualMedia.ImageAndVideo) { files ->
        val file = files.first()
        clip = file.uri.toString().takeIf { file.type.startsWith("video/") }
        send.run { url = Uploads.send(file, if (file.type.startsWith("video/")) UploadFor.Video else UploadFor.Image) { progress = it } }
    }
    CardHead("อัปโหลด")
    PillButton("เลือกไฟล์แล้วส่ง", pick, Modifier.fillMaxWidth(), kind = ButtonKind.Line, busy = send.busy)
    if (send.busy) ProgressBar(progress)
    send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
    if (url.isNotEmpty() && !send.busy) Text(url, style = Type.Sm)
    clip?.let {
        val video = rememberVideo(it)
        Video(video, Modifier.fillMaxWidth().height(320.dp))
        VideoBar(video)
    }
}
