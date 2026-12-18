package com.edity.app.hub.channel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.ChannelClip
import com.edity.app.core.generated.ChannelInput
import com.edity.app.core.generated.ChannelStats
import com.edity.app.core.net.Api
import com.edity.app.core.net.asJson
import com.edity.app.core.net.json
import com.edity.app.core.state.action
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityTextField
import com.edity.app.design.PillButton
import com.edity.app.design.Undo
import com.edity.app.hub.money.Books
import com.edity.app.shared.CallError
import com.edity.app.shared.Check
import com.edity.app.shared.DayField
import com.edity.app.shared.NumberField
import com.edity.app.shared.jsonSaver
import java.time.LocalDate
import kotlinx.serialization.Serializable

@Serializable
internal data class NumbersDraft(val account: String = "", val followers: Double = 0.0, val likes: Double = 0.0, val videos: Double = 0.0) {
    val ready get() = account.isNotBlank() && followers > 0
    /** a number that was left out keeps what today has already */
    val input get() = ChannelInput(account.trim(), followers, likes.takeIf { it > 0 }, videos.takeIf { it > 0 })

    companion object {
        /** starts from the newest numbers, or from what the profile says */
        fun of(s: ChannelStats) = NumbersDraft(s.url ?: s.profile?.url.orEmpty(), s.latest?.followers ?: s.profile?.followers ?: 0.0, s.latest?.likes ?: 0.0, s.latest?.videos ?: 0.0)
    }
}

/** the three numbers on a TikTok profile, whose profile it is, and the button that keeps them */
@Composable
internal fun NumbersForm(stats: ChannelStats, submit: String, onSaved: (ChannelStats) -> Unit) {
    var f by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(NumbersDraft.of(stats)) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val save = action("channel numbers")
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        EdityTextField(
            f.account, { f = f.copy(account = it) }, label = "ลิงก์โปรไฟล์ TikTok หรือชื่อบัญชี", placeholder = "tiktok.com/@name", keyboard = KeyboardType.Uri, maxLength = 300,
            check = { if (it.isBlank()) "ใส่ลิงก์โปรไฟล์หรือชื่อบัญชี" else null }, asked = asked,
        )
        NumberField("ผู้ติดตาม", f.followers, { f = f.copy(followers = it) }, suffix = "คน", check = needs("ใส่จำนวนผู้ติดตาม"), asked = asked)
        NumberField("ถูกใจทั้งหมด", f.likes, { f = f.copy(likes = it) }, suffix = "ครั้ง", placeholder = "ไม่บังคับ", max = 999_999_999.0)
        NumberField("จำนวนคลิป", f.videos, { f = f.copy(videos = it) }, suffix = "คลิป", placeholder = "ไม่บังคับ", ime = ImeAction.Done)
        CallError(save.error)
        PillButton(if (save.busy) "กำลังบันทึก" else submit, {
            asked = true
            if (f.ready) save.run { Undo.settled(); onSaved(Api.put("/v1/hub/channel", f.input.asJson())) }
        }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy)
    }
}

private fun needs(say: String): Check = { if (it.isBlank()) say else null }

@Serializable
internal data class ClipDraft(
    val url: String = "", val title: String = "", val postedAt: String? = null,
    val views: Double = 0.0, val likes: Double = 0.0, val comments: Double = 0.0, val shares: Double = 0.0,
    /** the clip it changes; null for a new one */
    val id: String? = null,
) {
    val wrongUrl get() = if (url.isBlank()) "วางลิงก์คลิปก่อน" else if (!Tiktok.containsMatchIn(url)) "ใส่ลิงก์ของคลิปใน TikTok" else null
    val ready get() = wrongUrl == null && views > 0
    /** an empty number is a zero here, and an empty name lets the server read it from the link */
    val body get() = json("url" to url.trim(), "title" to title.trim().ifEmpty { null }, "postedAt" to postedAt, "views" to views, "likes" to likes, "comments" to comments, "shares" to shares)

    companion object {
        private val Tiktok = Regex("(?i)tiktok\\.com/")
        fun of(c: ChannelClip) = ClipDraft(c.url, c.title, c.postedAt?.let { Books.day(it) }, c.views, c.likes, c.comments, c.shares, c.id)
    }
}

/** a clip by its link, or the numbers of one that is there */
@Composable
internal fun ClipSheet(open: Boolean, draft: ClipDraft, onChange: (ClipDraft) -> Unit, onClose: () -> Unit, onDelete: () -> Unit, onSaved: (ChannelStats) -> Unit) {
    val save = action("channel clip")
    var asked by rememberSaveable(open, draft.id) { mutableStateOf(false) }
    val new = draft.id == null
    BottomSheet(
        open, { if (!save.busy) { save.error = null; onClose() } }, if (new) "เพิ่มคลิป" else "แก้ตัวเลขของคลิป", help = if (new) "ดูตัวเลขได้ในแอป TikTok ที่หน้าคลิปของคุณ" else null,
        bottom = {
            CallError(save.error)
            PillButton(if (save.busy) "กำลังบันทึก" else if (new) "เพิ่มคลิป" else "บันทึก", {
                asked = true
                if (draft.ready) save.run { Undo.settled(); onSaved(Api.put("/v1/hub/channel/clips", draft.body)); onClose() }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            if (new) EdityTextField(draft.url, { onChange(draft.copy(url = it)) }, label = "ลิงก์คลิป", placeholder = "https://www.tiktok.com/@name/video/", keyboard = KeyboardType.Uri, maxLength = 500, check = { draft.copy(url = it).wrongUrl }, asked = asked)
            NumberField("ยอดดู", draft.views, { onChange(draft.copy(views = it)) }, suffix = "ครั้ง", max = 999_999_999.0, check = needs("ใส่ยอดดู"), asked = asked)
            NumberField("ถูกใจ", draft.likes, { onChange(draft.copy(likes = it)) }, placeholder = "ไม่บังคับ")
            NumberField("ความคิดเห็น", draft.comments, { onChange(draft.copy(comments = it)) }, placeholder = "ไม่บังคับ")
            NumberField("แชร์", draft.shares, { onChange(draft.copy(shares = it)) }, placeholder = "ไม่บังคับ")
            EdityTextField(draft.title, { onChange(draft.copy(title = it)) }, label = "ชื่อคลิป", placeholder = "ไม่บังคับ", help = if (new) "เว้นไว้ได้ Edity อ่านจากลิงก์ให้" else null, maxLength = 150, ime = ImeAction.Done)
            DayField("วันที่โพสต์", draft.postedAt, { onChange(draft.copy(postedAt = it)) }, to = LocalDate.parse(Books.today))
            if (!new) PillButton("ลบคลิปนี้", onDelete, Modifier.fillMaxWidth(), kind = ButtonKind.Danger, enabled = !save.busy)
        }
    }
}
