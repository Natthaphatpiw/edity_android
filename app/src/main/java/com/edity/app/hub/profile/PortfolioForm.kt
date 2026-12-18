package com.edity.app.hub.profile

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PortfolioItem
import com.edity.app.core.state.action
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.EdityTextField
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.shared.CallError
import com.edity.app.shared.Checks
import com.edity.app.shared.ChipPick
import com.edity.app.shared.ClipCover
import com.edity.app.shared.ClipPicker
import com.edity.app.shared.NumberField
import com.edity.app.shared.PictureField
import kotlinx.serialization.Serializable

/** a piece being added: from a post that is already out, or a clip of the library */
@Serializable
data class PortfolioDraft(val title: String = "", val brand: String = "", val url: String = "", val thumb: String = "", val platform: String = "tiktok", val views: Double = 0.0, val video: CreatorVideo? = null) {
    fun take(v: CreatorVideo) = copy(video = v.copy(projectJson = null), thumb = v.thumb.orEmpty(), title = title.ifBlank { v.title.take(80) })

    // an address typed without its https:// would be dropped by the server
    val piece get() = PortfolioItem(
        title = title.trim(), platform = platform, views = views, thumb = thumb, videoUrl = video?.url, brand = brand.trim().ifEmpty { null },
        url = url.trim().ifEmpty { null }?.let { if ("://" in it) it else "https://$it" },
    )
}

@Composable
internal fun PortfolioForm(open: Boolean, draft: PortfolioDraft, onChange: (PortfolioDraft) -> Unit, onClose: () -> Unit, save: suspend (PortfolioItem) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val act = action("add piece")
    BottomSheet(
        open, { if (!act.busy) onClose() }, "เพิ่มผลงาน",
        bottom = {
            CallError(act.error)
            PillButton(if (act.busy) "กำลังบันทึก" else "เพิ่มในโปรไฟล์", { act.run { save(draft.piece); onClose() } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = draft.title.isNotBlank(), busy = act.busy)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            val v = draft.video
            if (v != null) Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                ClipCover(v, Modifier.size(54.dp, 96.dp), Corner.tile)
                Column(Modifier.weight(1f)) {
                    Text("ใช้คลิปจากคลังวิดีโอ นายจ้างกดเล่นได้ในหน้าโปรไฟล์", style = Type.Sm, color = Palette.Ink2)
                    FlowRow(Modifier.offset(x = (-8).dp)) {
                        LinkButton("เปลี่ยนคลิป", { choosing = true })
                        LinkButton("ไม่ใช้คลิปนี้", { onChange(draft.copy(video = null, thumb = "")) })
                    }
                }
            } else {
                Labelled("ภาพปก") { PictureField("ใส่ภาพปก", draft.thumb, { onChange(draft.copy(thumb = it)) }, "piece", ratio = 9f / 16f) }
                PillButton("ใช้คลิปจากคลังวิดีโอแทน", { choosing = true }, kind = ButtonKind.Line)
            }
            EdityTextField(draft.title, { onChange(draft.copy(title = it)) }, label = "ชื่อผลงาน", help = "สินค้าและแนวคลิป เช่น รีวิวเซรั่ม 7 วัน", maxLength = 80, ime = ImeAction.Next)
            EdityTextField(draft.brand, { onChange(draft.copy(brand = it)) }, label = "แบรนด์ที่ทำให้", placeholder = "ไม่บังคับ", maxLength = 60)
            Labelled("ลงที่ช่องไหน") { ChipPick(Labels.platforms, draft.platform, { onChange(draft.copy(platform = it)) }) }
            EdityTextField(draft.url, { onChange(draft.copy(url = it)) }, label = "ลิงก์โพสต์จริง", placeholder = "https://", help = "นายจ้างกดไปดูคลิปและยอดจริงได้", check = Checks.site, keyboard = KeyboardType.Uri, maxLength = 300, ime = ImeAction.Next)
            NumberField("ยอดดู", draft.views, { onChange(draft.copy(views = it)) }, suffix = "ครั้ง", ime = ImeAction.Done)
        }
    }
    ClipPicker(choosing, { choosing = false }, "เลือกคลิปจากคลัง") { onChange(draft.take(it)) }
}
