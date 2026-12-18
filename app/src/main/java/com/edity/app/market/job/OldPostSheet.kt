package com.edity.app.market.job

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.state.action
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonSize
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.shared.CallError

/** A post written elsewhere, from a Facebook group say, read by the AI into the fields. Only what the text says is filled in */
@Composable
internal fun OldPostSheet(open: Boolean, onClose: () -> Unit, d: JobDraft) {
    var text by rememberSaveable { mutableStateOf("") }
    var asked by rememberSaveable { mutableStateOf(false) }
    val read = action("read old post")
    BottomSheet(
        open, { if (!read.busy) onClose() }, "วางโพสต์เดิม", help = "AI จะแยกรายละเอียด งบ จำนวนคน และกำหนดส่งลงช่องให้ แก้ได้ก่อนลงประกาศ",
        bottom = {
            CallError(read.error)
            PillButton(if (read.busy) "กำลังแยกลงช่อง" else "แยกลงช่องให้", {
                asked = true
                if (short(text) == null) read.run { d.readOld(text); onClose() }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = read.busy)
            Text("ใช้เครดิตตามจริง", Modifier.fillMaxWidth().padding(top = 2.dp), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
        },
    ) {
        TextArea(text, { text = it }, label = "ข้อความในโพสต์", minLines = 8, maxLines = 14, maxLength = 6000, enabled = !read.busy, check = ::short, asked = asked)
    }
}

private fun short(text: String) = if (text.trim().length < 20) "วางข้อความอย่างน้อย 20 ตัวอักษร" else null
