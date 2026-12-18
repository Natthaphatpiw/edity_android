package com.edity.app.hub.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.PlannerCheck
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.focusEdge
import com.edity.app.design.press
import java.util.UUID

/** the work broken into small steps, ticked one by one */
@Composable
internal fun PlannerSteps(draft: PlannerDraft) {
    val list = draft.f.checklist
    var step by rememberSaveable { mutableStateOf("") }
    fun change(now: Boolean = true, to: (List<PlannerCheck>) -> List<PlannerCheck>) = draft.set("checklist", now) { copy(checklist = to(checklist)) }
    fun add() {
        val text = step.trim().take(160).ifEmpty { return }
        if (list.size >= 30) return
        change { it + PlannerCheck("c_" + UUID.randomUUID().toString().take(8), text, false) }
        step = ""
    }
    EdityCard {
        CardHead("เช็กลิสต์", sub = if (list.isEmpty()) "แตกงานเป็นขั้นเล็กๆ แล้วติ๊กทีละขั้น" else "ทำแล้ว ${list.count { it.done }} จาก ${list.size} ขั้น")
        Column(Modifier.padding(top = 6.dp)) {
            list.forEach { c ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.offset(x = (-13).dp).size(48.dp).clip(Corner.pill).toggleable(c.done, role = Role.Checkbox) { on -> change { l -> l.map { if (it.id == c.id) it.copy(done = on) else it } } }.semantics { contentDescription = c.text },
                        contentAlignment = Alignment.Center,
                    ) { Box(Modifier.size(22.dp).background(if (c.done) Palette.Ink else Palette.Card, Corner.pill).border(1.5.dp, if (c.done) Palette.Ink else Palette.N300, Corner.pill), contentAlignment = Alignment.Center) { if (c.done) Icon(Glyph.Check, size = 14.dp, tint = Palette.Card, weight = 3f) } }
                    val touch = remember { MutableInteractionSource() }
                    BasicTextField(
                        c.text, { t -> change(now = false) { l -> l.map { if (it.id == c.id) it.copy(text = t.take(160)) else it } } },
                        Modifier.weight(1f).offset(x = (-18).dp).focusEdge(touch, Corner.tile).padding(horizontal = 10.dp, vertical = 8.dp).semantics { contentDescription = "ขั้นตอน" },
                        textStyle = Type.Base.copy(color = if (c.done) Palette.Ink2 else Palette.Ink, textDecoration = if (c.done) TextDecoration.LineThrough else null),
                        keyboardOptions = KeyboardOptions(KeyboardCapitalization.Sentences, imeAction = ImeAction.Done), cursorBrush = SolidColor(Palette.Ink), interactionSource = touch,
                    )
                    Box(Modifier.offset(x = 12.dp).size(48.dp).press(Corner.pill) { change { l -> l.filter { it.id != c.id } } }.semantics { contentDescription = "ลบขั้น ${c.text}" }, contentAlignment = Alignment.Center) { Icon(Glyph.Close, size = 17.dp, tint = Palette.Ink2) }
                }
            }
        }
        if (list.size < 30) Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            EdityTextField(step, { step = it }, Modifier.weight(1f), placeholder = "เพิ่มขั้นตอน", maxLength = 160, onIme = ::add)
            PillButton("เพิ่ม", ::add, kind = ButtonKind.Line, enabled = step.isNotBlank())
        } else Text("ครบ 30 ขั้นแล้ว", Modifier.padding(top = 8.dp), style = Type.Sm, color = Palette.Ink2)
    }
}
