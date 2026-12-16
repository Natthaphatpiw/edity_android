package com.edity.app.make.versions

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.format.fileSize
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.action
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.NetImage
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Toasts
import com.edity.app.editor.Editor
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.keepInGallery
import com.edity.app.shared.shareFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** the finished versions, ready to be saved or opened */
@Composable
internal fun MadeVersions(made: List<CreatorVideo>) = EdityCard {
    val nav = LocalNav.current
    CardHead("เก็บเข้าคลังแล้ว ${made.size} คลิป", sub = "ลงหรือยิงแอดพร้อมกันด้วยงบเท่ากัน 2 ถึง 3 วัน แล้วเก็บแบบที่คนดูเกิน 3 วินาทีมากที่สุดไว้")
    made.forEachIndexed { i, v ->
        if (i > 0) Hairline()
        ListRow(
            v.variantLabel ?: v.title, sub = "${clock(v.duration)} ${fileSize(v.bytes)}", onClick = { nav.open(HubRoute.VideoDetail(v.id)) },
            media = { NetImage(v.thumb, Modifier.size(40.dp, 60.dp), shape = Corner.tag) }, trailing = { SaveClip(v) }, chevron = false,
        )
    }
}

/** brings a clip of the library into the phone's gallery */
@Composable
internal fun SaveClip(v: CreatorVideo) {
    val context = LocalContext.current
    val save = action("save ${v.id}")
    RoundIconButton("ดาวน์โหลด ${v.variantLabel ?: v.title}", { save.run { try { saveClip(context, v) } catch (e: ApiException) { Toasts.show(e.message) } } }, glyph = Glyph.Download, enabled = !save.busy)
}

internal suspend fun saveClip(context: Context, v: CreatorVideo, onProgress: (Float) -> Unit = {}) {
    val id = Editor.newId("ast")
    try {
        if (!Editor.fetch(MediaAsset(id = id, kind = "video", name = v.title, url = v.url), onProgress)) throw ApiException(0, "โหลดวิดีโอไม่สำเร็จ ตรวจสัญญาณแล้วลองใหม่")
        val file = Editor.file(id) ?: throw ApiException(400, "เปิดคลิปนี้ไม่ได้")
        context.keepInGallery(withContext(Dispatchers.IO) { file.copyTo(shareFile("${v.title}.${file.extension}"), overwrite = true) }, "video/mp4")
    } finally {
        withContext(NonCancellable) { Editor.discard(listOf(id)) }
    }
}
