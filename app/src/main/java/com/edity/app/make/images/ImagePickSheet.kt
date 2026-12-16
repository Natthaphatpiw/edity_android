package com.edity.app.make.images

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import com.edity.app.core.media.Picked
import com.edity.app.core.session.Session
import com.edity.app.design.BottomSheet
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone

/** the image studio in a sheet, for a page that needs a picture: at most [room] come back */
@Composable
internal fun ImagePickSheet(open: Boolean, room: Int, onClose: () -> Unit, onUse: (List<Picked>) -> Unit) {
    if (open) LaunchedEffect(Session.user?.id) { ImageDesk.open() }
    BottomSheet(open, onClose, "สร้างภาพสำหรับคลิป", bottom = { DrawButton() }) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ImageForm()
            PictureCredits()
            if (!ImageDesk.kept) Notice("เครื่องนี้เก็บรายการภาพไว้ให้ไม่ได้ บันทึกภาพที่ชอบไว้ก่อนปิดแอป", tone = NoticeTone.Warn)
            PictureShelf(room.coerceAtLeast(1)) { ImageDesk.files(room).takeIf { it.isNotEmpty() }?.let(onUse) }
        }
    }
}
