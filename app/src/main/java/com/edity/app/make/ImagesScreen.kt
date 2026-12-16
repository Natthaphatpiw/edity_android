package com.edity.app.make

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.Session
import com.edity.app.design.Heading
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.CutOrder
import com.edity.app.make.images.DrawButton
import com.edity.app.make.images.ImageDesk
import com.edity.app.make.images.ImageForm
import com.edity.app.make.images.PictureCredits
import com.edity.app.make.images.PictureShelf
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Tab

/** Pictures for a clip: drawn, changed or found, kept on this phone */
@Composable
fun ImagesScreen() {
    val nav = LocalNav.current
    val list = rememberLazyListState()
    LaunchedEffect(Session.user?.id) { ImageDesk.open() }
    var seen by rememberSaveable { mutableIntStateOf(ImageDesk.arrived) }
    LaunchedEffect(ImageDesk.arrived) { if (ImageDesk.arrived != seen) { seen = ImageDesk.arrived; list.animateScrollToItem(list.layoutInfo.totalItemsCount - 1) } }
    var answered by rememberSaveable { mutableIntStateOf(ImageDesk.called) }
    LaunchedEffect(ImageDesk.called) { if (ImageDesk.called != answered) { answered = ImageDesk.called; list.animateScrollToItem(1) } }

    Page("สร้างภาพ", state = list, bottom = { DrawButton() }) {
        item(key = "head") {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Heading("สร้างภาพสำหรับคลิป", style = Type.Xl2)
                Text("วาดภาพประกอบ ภาพบรรยากาศ หรือภาพไดคัท แก้ภาพที่ได้ต่อจนถูกใจ หรือเลือกรูปสินค้ามาแต่งให้สะอาด แล้วบันทึกหรือใส่เข้าคลิปได้เลย", Modifier.padding(top = 4.dp), color = Palette.N700)
            }
        }
        item(key = "form") { ImageForm() }
        item(key = "credits") { PictureCredits() }
        if (!ImageDesk.kept) item(key = "full") { Notice("เครื่องนี้เก็บรายการภาพไว้ให้ไม่ได้ บันทึกภาพที่ชอบไว้ก่อนปิดแอป", tone = NoticeTone.Warn) }
        item(key = "shelf") {
            PictureShelf(room = CutOrder.PICTURES) {
                val files = ImageDesk.files(CutOrder.PICTURES)
                if (files.isNotEmpty()) { CutDesk.addPictures(files) { }; nav.openTab(Tab.Edity) }
            }
        }
    }
}
