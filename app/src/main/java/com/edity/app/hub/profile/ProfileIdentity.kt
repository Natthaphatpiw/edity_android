package com.edity.app.hub.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.HandleCheck
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.action
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityTextField
import com.edity.app.design.Hairline
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.employer.campaign.name
import com.edity.app.hub.deals.message
import com.edity.app.market.FormCard
import com.edity.app.shared.OfferBox
import com.edity.app.shared.PictureField
import com.edity.app.shared.PriceCoach
import com.edity.app.shared.jsonSaver
import kotlinx.coroutines.delay

/** name, picture, address and introduction, with a draft by the AI to pick from */
@Composable
internal fun ProfileIdentity(f: ProfileDraft, own: String, onChange: (ProfileDraft) -> Unit) {
    val taken = handleTaken(f.handle, own)
    FormCard("ตัวตน", sub = "ชื่อ รูป และคำแนะนำตัวสั้น ๆ ที่ขึ้นบนสุดของโปรไฟล์") {
        PictureField("ใส่รูปโปรไฟล์", f.avatar, { onChange(f.copy(avatar = it)) }, "avatar", round = true)
        EdityTextField(f.name, { onChange(f.copy(name = it)) }, label = "ชื่อที่ใช้ในวงการ", help = "ชื่อช่องหรือชื่อที่คนดูรู้จัก", maxLength = 60, ime = ImeAction.Next)
        EdityTextField(
            f.handle, { t -> onChange(f.copy(handle = t.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '_' }.take(24))) }, label = "ชื่อลิงก์โปรไฟล์", placeholder = "a-z ตัวเลข จุด ขีดล่าง",
            help = "ลิงก์ของคุณ: edity/hire/creators/${f.handle.ifEmpty { "ชื่อลิงก์" }}", keyboard = KeyboardType.Ascii, ime = ImeAction.Next,
            error = taken, check = { if (it.length in 1..2) "ชื่อลิงก์ต้องยาว 3 ถึง 24 ตัว" else null },
        )
        EdityTextField(f.tagline, { onChange(f.copy(tagline = it)) }, label = "คำโปรย", placeholder = "เช่น รีวิวสกินแคร์ผิวแพ้ง่าย พูดตรง ไม่อวย", help = "บรรทัดเดียวใต้ชื่อ บอกว่าคุณทำคลิปแนวไหนให้ใครดู", maxLength = 80, ime = ImeAction.Next)
        TextArea(
            f.bio, { onChange(f.copy(bio = it)) }, label = "แนะนำตัว", help = "ทำคอนเทนต์แนวไหน จุดเด่นคืออะไร คนดูเป็นใคร รับงานแบบไหน",
            check = { t -> t.trim().length.let { if (it in 1..39) "อีก ${40 - it} ตัวอักษรถึงขั้นต่ำ" else null } }, minLines = 4, maxLines = 12, maxLength = 600,
        )
        BioHelp(f, onChange)
        EdityTextField(f.city, { onChange(f.copy(city = it)) }, label = "จังหวัดที่อยู่", help = "มีผลกับงานที่ต้องไปถ่ายที่ร้านหรือรับของด่วน", maxLength = 60)
    }
}

/** Why an address cannot be used, asked a moment after the last letter. Says nothing when it could not be asked: saving looks again */
@Composable
private fun handleTaken(handle: String, own: String): String? {
    var said by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(handle, own) {
        said = null
        if (handle.length < 3 || handle == own) return@LaunchedEffect
        delay(400)
        try { said = Api.get<HandleCheck>("/v1/hub/handle", "value" to handle).let { if (it.ok) null else it.message } } catch (_: ApiException) { }
    }
    return said
}

@Composable
private fun BioHelp(f: ProfileDraft, onChange: (ProfileDraft) -> Unit) {
    var draft by rememberSaveable(stateSaver = jsonSaver<PriceCoach?>()) { mutableStateOf(null) }
    val write = action("write bio")
    OfferBox(
        "นึกไม่ออก ให้ AI ร่างคำโปรยและแนะนำตัวให้เลือก ใช้เครดิตตามจริง", if (draft == null) "ให้ AI ช่วยร่าง" else "ร่างใหม่",
        {
            write.run {
                if (f.categories.isEmpty()) throw ApiException(400, "เลือกหมวดที่ทำด้านล่างก่อน AI จะได้เขียนตรงกับแนวของคุณ")
                draft = PriceCoach.ask(f.niche, f.platforms, f.style, useAi = true)
                Session.refreshCredits()
            }
        },
        busy = "กำลังร่าง".takeIf { write.busy }, error = write.error,
    ) {
        draft?.let { d ->
            Hairline()
            Offered("คำโปรย", d.tagline.orEmpty().take(80), f.tagline) { onChange(f.copy(tagline = it)) }
            Offered("แนะนำตัว", d.bio.orEmpty().take(600), f.bio) { onChange(f.copy(bio = it)) }
        }
    }
}

@Composable
private fun Offered(name: String, text: String, now: String, take: (String) -> Unit) {
    if (text.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(name, style = Type.Sm, color = Palette.N700)
        Text(text)
        PillButton(if (now == text) "ใช้อยู่" else "ใช้ข้อความนี้", { take(text) }, kind = ButtonKind.Line, size = ButtonSize.Small, enabled = now != text)
    }
}
