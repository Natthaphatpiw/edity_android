package com.edity.app.market.review

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.ReviewComment
import com.edity.app.core.session.Session
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Chip
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SideScroll
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.VideoState
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.market.Composer
import com.edity.app.market.Folded
import com.edity.app.shared.Facts
import kotlin.math.round

/** What was said about this version, by the moment of the clip; the rounds before it folded away */
@Composable
internal fun ReviewComments(desk: ReviewDesk, owner: Boolean, onSeek: (Double) -> Unit) {
    val now = desk.current
    val old = desk.earlier
    EdityCard {
        Heading("คอมเมนต์" + if (now.isEmpty()) "" else " ${now.size}")
        if (now.isEmpty()) Text(if (desk.canWrite) "หยุดคลิปตรงจุดที่อยากพูดถึง แล้วพิมพ์ด้านล่าง" else "ไม่มีคอมเมนต์ในรอบนี้", Modifier.padding(vertical = 6.dp), style = Type.Sm, color = Palette.Ink2)
        now.forEachIndexed { i, c -> if (i > 0) Hairline(); CommentRow(desk, c, owner, onSeek) }
        if (old.isNotEmpty()) {
            Hairline()
            Folded("คอมเมนต์รอบก่อน ${old.size}") { old.forEachIndexed { i, c -> if (i > 0) Hairline(); CommentRow(desk, c, owner, onSeek) } }
        }
    }
}

@Composable
private fun CommentRow(desk: ReviewDesk, c: ReviewComment, owner: Boolean, onSeek: (Double) -> Unit) {
    Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(clock(c.timeSec), { onSeek(c.timeSec) }, Modifier.semantics { contentDescription = "ไปที่ ${clock(c.timeSec)}" }, kind = ButtonKind.Sky, size = ButtonSize.Small)
        Column(Modifier.weight(1f).padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            SelectionContainer { Text(c.text, color = if (c.resolved) Palette.Ink2 else Palette.Ink) }
            Facts(c.authorName + if (c.authorRole == "owner") " (เจ้าของคลิป)" else "", Labels.reviewTags[c.tag], if (c.resolved) "แก้แล้ว" else null)
        }
        if (owner && c.authorRole == "client") Box(
            Modifier.size(48.dp).press(Corner.pill, role = Role.Checkbox) { desk.tick(c) }.semantics { contentDescription = "แก้แล้ว"; selected = c.resolved },
            contentAlignment = Alignment.Center,
        ) { Box(Modifier.size(34.dp).background(if (c.resolved) Palette.GoodTint else Palette.N100, Corner.pill), contentAlignment = Alignment.Center) { Icon(Glyph.Check, size = 17.dp, tint = if (c.resolved) Palette.Good else Palette.Muted, weight = 2.6f) } }
    }
}

/** One line to write in. The moment being talked about stands still while typing */
@Composable
internal fun CommentBar(desk: ReviewDesk, video: VideoState, owner: Boolean, onWriting: (Boolean) -> Unit) {
    val focus = LocalFocusManager.current
    var text by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    var time by rememberSaveable { mutableStateOf<Double?>(null) }
    var writing by remember { mutableStateOf(false) }
    val at = time ?: video.seconds
    val named = Session.signedIn || desk.name.isNotBlank()
    desk.sending.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
    if (writing || text.isNotEmpty()) {
        Row(Modifier.padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Duo(DuoIcon.Chat, size = 20.dp)
            NumberText("ที่วินาที ${clock(at)}", Modifier.weight(1f), style = Type.Sm.medium)
            if (time != null) LinkButton("ใช้ตำแหน่งที่เล่นอยู่", { time = null })
        }
        if (!owner) SideScroll(gap = 8.dp) { Labels.reviewTags.forEach { (id, label) -> item(key = id) { Chip(label, tag == id, { tag = if (tag == id) "" else id }) } } }
        if (!Session.signedIn) EdityTextField(desk.name, { desk.name = it }, placeholder = "ชื่อของคุณ", maxLength = 60, autofill = ContentType.PersonFullName)
    }
    Composer(
        text, { text = it.take(600) }, "ปักคอมเมนต์ที่ ${clock(at)}", busy = desk.sending.busy, label = "ปักคอมเมนต์", ready = named,
        onSend = { desk.pin(text.trim(), at, tag) { text = ""; tag = ""; time = null; focus.clearFocus() } },
    ) { on ->
        writing = on
        onWriting(on)
        if (on) { video.pause(); if (time == null) time = round(video.seconds * 10) / 10 } else if (text.isEmpty()) time = null
    }
}
