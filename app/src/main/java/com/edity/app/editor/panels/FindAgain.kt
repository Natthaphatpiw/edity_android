package com.edity.app.editor.panels

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.Picked
import com.edity.app.core.media.pickFiles
import com.edity.app.core.media.pickMedia
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.PillButton
import com.edity.app.design.kept
import com.edity.app.editor.engine.asset
import com.edity.app.editor.engine.isAudio
import com.edity.app.editor.engine.isImage
import com.edity.app.editor.room.EditorModel
import com.edity.app.editor.room.bring

/** The file of an asset is not on this phone: picking it again puts it back under the same id. Returns what asks for one */
@Composable
internal fun findAgain(model: EditorModel): (MediaAsset) -> Unit {
    var wanted by rememberSaveable { mutableStateOf<String?>(null) }
    var open by rememberSaveable { mutableStateOf(false) }
    val a = model.project.asset(wanted)
    fun back(files: List<Picked>) {
        val id = wanted ?: return
        model.bring(files.take(1), id) { model.found(id) }
    }
    val pictures = pickMedia(PickVisualMedia.ImageOnly, onPicked = ::back)
    val videos = pickMedia(PickVisualMedia.VideoOnly, onPicked = ::back)
    val imageFiles = pickFiles("image/*", onPicked = ::back)
    val videoFiles = pickFiles("video/*", onPicked = ::back)
    val soundFiles = pickFiles("audio/*", onPicked = ::back)
    val shown = kept(a)
    BottomSheet(open && a != null, { open = false }, "ไม่พบไฟล์ในเครื่องนี้", help = "เลือก “${shown?.name.orEmpty()}” อีกครั้ง แล้วงานที่ตัดไว้จะกลับมาเหมือนเดิม") {
        if (shown?.isAudio == false) PillButton("เลือกจากแกลเลอรี", { open = false; if (shown.isImage) pictures() else videos() }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        PillButton("เลือกจากไฟล์", { open = false; if (shown?.isAudio == true) soundFiles() else if (shown?.isImage == true) imageFiles() else videoFiles() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
    }
    return { wanted = it.id; open = true }
}
