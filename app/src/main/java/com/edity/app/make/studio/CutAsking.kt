package com.edity.app.make.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.clock
import com.edity.app.core.generated.ConfirmProduct
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityTextField
import com.edity.app.design.Fill
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.LinkButton
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.make.cut.Cut
import com.edity.app.make.cut.CutQuestions
import com.edity.app.make.cut.TypedAccents
import com.edity.app.make.cut.withoutPictographs
import com.edity.app.nav.LocalNav

/** What Edity asks before it cuts: one question open at a time, the others folded to their answer. Each starts on the recommended choice */
@Composable
internal fun CutAsking(q: CutQuestions) {
    val nav = LocalNav.current
    val shown = q.shown
    val onlyNames = q.ask.questions.isEmpty() && q.products.isNotEmpty()
    var open by rememberSaveable(q) { mutableStateOf(q.ask.questions.firstOrNull()?.id) }
    val seen = remember(q) { mutableStateListOf<String>() }
    var noting by rememberSaveable(q) { mutableStateOf(false) }
    val at = shown.indexOfFirst { it.id == open }.coerceAtLeast(0)
    fun turn(to: String?) {
        open?.let { if (it !in seen) seen += it }
        open = to
    }

    SheetPage(
        head = { EditySays(if (onlyNames) "ตรวจชื่อสินค้าก่อนตัด" else "ขอถามก่อนตัด ${shown.size}\u00A0ข้อ") },
        bar = { RoundIconButton("ปิดหน้านี้", { nav.back() }, Modifier.align(Alignment.CenterEnd), glyph = Glyph.Close) },
        bottom = { PillButton("ยืนยันและเริ่มตัดต่อ", { Cut.answer(q.reply()) }, Modifier.fillMaxWidth(), size = ButtonSize.Large) },
        gap = 18.dp,
    ) {
        val intro = withoutPictographs(q.ask.intro).ifEmpty { "ปรับแต่งสไตล์ที่ต้องการแล้วกดเริ่มได้เลย" }
        Text(if (onlyNames) "ชื่อเหล่านี้จะขึ้นบนคลิป แก้ให้ถูกก่อนได้เลย ถ้าถูกแล้วกดเริ่มตัดต่อ" else intro, color = Palette.Ink2)
        if (shown.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                NumberText(if (open == null) "${shown.size} ข้อ" else "ข้อ ${at + 1} จาก ${shown.size}", style = Type.Sm, color = Palette.Ink2)
                ProgressBar(if (open == null) 1f else (at + 1f) / shown.size, Modifier.weight(1f), label = "คำถาม")
            }
            shown.forEachIndexed { i, one ->
                key(one.id) {
                    QuestionCard(q, one, i + 1, open == one.id, one.id in seen, onTurn = { turn(if (open == one.id) null else one.id) }, onNext = shown.getOrNull(i + 1)?.let { next -> { turn(next.id) } })
                }
            }
        }
        if (q.products.isNotEmpty()) ProductNames(q)
        if (q.summary.isNotEmpty()) Fill {
            Text("คลิปของคุณ", style = Type.Sm.medium)
            Text(q.summary, style = Type.Sm, color = Palette.Ink2)
        }
        if (noting) TextArea(q.note, { q.note = it }, label = "หมายเหตุเพิ่มเติม", placeholder = "เช่น เน้นคำว่าราคาหลักร้อยให้ชัด หรือไม่ต้องใส่เพลงเลย", minLines = 1, maxLines = 4)
        else LinkButton("เพิ่มหมายเหตุเพิ่มเติม (ไม่บังคับ)", { noting = true }, Modifier.offset(x = (-8).dp).heightIn(min = 48.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("ข้าม ใช้ค่าแนะนำ", { Cut.answer(q.skipped()) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            PillButton("ยกเลิก", Cut::cancel, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)
        }
    }
}

/** The names the AI read from the packaging. They go on screen, so they are put right first */
@Composable
private fun ProductNames(q: CutQuestions) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Heading("ชื่อสินค้าที่ AI อ่านได้", style = Type.Lg.semibold)
            Text("แก้ชื่อแบรนด์ ชื่อรุ่น หรือเบอร์สีให้ตรงกับของจริง ชื่อที่นี่คือชื่อที่จะขึ้นบนคลิป", style = Type.Sm, color = Palette.Ink2)
        }
        for (p in q.products) key(p.key) {
            fun set(new: ConfirmProduct) { q.products = q.products.map { if (it.key == p.key) new else it } }
            val brand = TypedAccents.fix(p.brand)
            val name = TypedAccents.fix(p.name)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EdityTextField(p.brand, { set(p.copy(brand = it)) }, placeholder = "แบรนด์", maxLength = 60)
                EdityTextField(p.name, { set(p.copy(name = it)) }, placeholder = "ชื่อรุ่น เบอร์สี", maxLength = 100, ime = ImeAction.Done)
                if (brand.pairs.isNotEmpty() || name.pairs.isNotEmpty()) PillButton("เปลี่ยน ${TypedAccents.label(brand.pairs + name.pairs)}", { set(p.copy(brand = brand.text, name = name.text)) }, kind = ButtonKind.Line, size = ButtonSize.Small)
                NumberText("นาที ${clock(p.at)}", style = Type.Sm, color = Palette.Ink2)
            }
        }
    }
}
