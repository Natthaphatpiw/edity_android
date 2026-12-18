package com.edity.app.hub.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.ScriptComplianceFlag
import com.edity.app.core.generated.ScriptData
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.FormPage
import com.edity.app.design.Glyph
import com.edity.app.design.LinkButton
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.OptionCard
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.hub.deals.message
import com.edity.app.shared.CallError
import com.edity.app.shared.ComplianceAnswer

/** A written script: pick the opening, change the words, swap risky claims, then read it while filming. [saveLabel] is null once it is kept */
@Composable
internal fun ScriptPage(
    script: ScriptData, change: (ScriptData) -> Unit, onBack: () -> Unit, rewrite: () -> Unit,
    saveLabel: String?, save: suspend () -> Unit, read: () -> Unit, cut: suspend () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val keep = action("keep")
    val toStudio = action("cut")
    FormPage(
        script.product.ifBlank { "สคริปต์" }, onBack = onBack,
        actions = {
            Box {
                RoundIconButton("เพิ่มเติม", { menu = true }, glyph = Glyph.MoreVertical)
                Menu(menu, { menu = false }, listOf(MenuItem("เขียนใหม่", glyph = Glyph.Refresh, onClick = rewrite), MenuItem("ถ่ายแล้ว ส่งไปตัด", DuoIcon.Scissors) { toStudio.run(cut) }))
            }
        },
        bottom = {
            CallError(keep.error ?: toStudio.error)
            PillButton("เปิดบทให้อ่านตอนถ่าย", read, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            if (saveLabel != null || keep.done) PillButton(saveLabel.orEmpty(), { keep.run { save() } }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, busy = keep.busy, done = keep.done, doneText = "เก็บบทแล้ว")
            else PillButton("ถ่ายแล้ว ส่งไปตัด", { toStudio.run(cut) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, busy = toStudio.busy)
        },
    ) {
        if (script.compliance.isNotEmpty()) RiskyWords(script, change)
        EdityCard {
            CardHead("เปิดเรื่องด้วยประโยคไหน")
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // the chosen opening is the first one: every reader of the script starts there
                script.hooks.forEachIndexed { i, h -> OptionCard(h.text, i == 0, { if (i > 0) change(script.copy(hooks = listOf(h) + (script.hooks - h))) }, text = "${h.angle} ภาพ: ${h.visualTip}") }
            }
        }
        SpokenLines(script, change)
        if (script.directorTips.isNotEmpty()) EdityCard {
            CardHead("ก่อนกดถ่าย")
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                script.directorTips.forEach { t -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Spacer(Modifier.padding(top = 10.dp).size(5.dp).background(Palette.N400, Corner.pill)); Text(t) } }
            }
        }
    }
}

@Composable
private fun RiskyWords(script: ScriptData, change: (ScriptData) -> Unit) {
    fun swap(f: ScriptComplianceFlag) {
        fun fix(s: String) = s.replace(f.phrase, f.safeAlternative)
        change(script.copy(hooks = script.hooks.map { it.copy(text = fix(it.text)) }, lines = script.lines.map { it.copy(spoken = fix(it.spoken), onScreenText = it.onScreenText?.let(::fix)) }, compliance = script.compliance.filter { it.phrase != f.phrase }))
    }
    EdityCard {
        CardHead("มีคำที่ควรเปลี่ยน ${script.compliance.size} จุด")
        script.compliance.forEach { f ->
            Column(Modifier.padding(top = 12.dp).fillMaxWidth().background(Palette.WarnTint, Corner.inner).padding(14.dp)) {
                Text(buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Medium)) { append("“${f.phrase}”") }; append(" เปลี่ยนเป็น “${f.safeAlternative}”") })
                Text(f.reason, Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Warn)
                PillButton("เปลี่ยนให้", { swap(f) }, Modifier.padding(top = 10.dp), kind = ButtonKind.Line, size = ButtonSize.Small)
            }
        }
    }
}

@Composable
private fun SpokenLines(script: ScriptData, change: (ScriptData) -> Unit) {
    val check = action("check words")
    val now by rememberUpdatedState(script)
    val changed by rememberUpdatedState(change)
    EdityCard {
        CardHead("บทพูด")
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            script.lines.forEachIndexed { i, l ->
                Column {
                    TextArea(l.spoken, { t -> change(script.copy(lines = script.lines.mapIndexed { k, x -> if (k == i) x.copy(spoken = t) else x })) }, label = "${l.timeRange}  ${l.section}", minLines = 2, maxLines = 10, maxLength = 1200)
                    Text("ภาพ: ${l.visual}" + l.onScreenText?.ifBlank { null }?.let { " ขึ้นจอ: $it" }.orEmpty(), Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
                }
            }
        }
        Text("แก้บทเองได้ การตรวจคำเป็นตัวช่วยเตือน ไม่ใช่คำรับรองจาก อย. หรือ TikTok", Modifier.padding(top = 16.dp), style = Type.Sm, color = Palette.Ink2)
        check.error?.let { Text(it.message, style = Type.Sm, color = Palette.Bad) }
        // no AI and no credits: the server's own list
        LinkButton(if (check.busy) "กำลังตรวจคำ" else "ตรวจคำเสี่ยงอีกครั้ง", {
            check.run {
                val text = (script.hooks.map { it.text } + script.lines.flatMap { listOf(it.spoken, it.onScreenText.orEmpty()) }).joinToString("\n").take(5000)
                val c = Api.post<ComplianceAnswer>("/v1/ai-tools/compliance", json("text" to text))
                if (now.compliance != c.flags || now.safeScore != c.safeScore) changed(now.copy(compliance = c.flags, safeScore = c.safeScore))
                Toasts.show(if (c.flags.isEmpty()) "ไม่พบคำเสี่ยง" else "มี ${c.flags.size} จุดที่ควรเปลี่ยน")
            }
        }, Modifier.offset(x = (-8).dp), enabled = !check.busy)
    }
}
