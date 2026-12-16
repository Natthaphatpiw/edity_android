package com.edity.app.make

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.core.session.Session
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Icon
import com.edity.app.design.Labelled
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SampleTag
import com.edity.app.design.Segmented
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.raised
import com.edity.app.editor.openEditor
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.freeAi
import com.edity.app.make.cut.quietly
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.templates.MadeTemplate
import com.edity.app.make.templates.PublishTemplate
import com.edity.app.make.templates.TemplateMaker
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.CallError
import kotlinx.coroutines.launch

/** A template from one sentence: the AI lays out what to film, the words, the sounds and the music */
@Composable
fun TemplateNewScreen() {
    val nav = LocalNav.current
    val maker = TemplateMaker
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val spec = maker.spec
    val making = maker.busy == TemplateMaker.Busy.Making
    LaunchedEffect(Unit) { quietly { Ai.load() } }
    var seen by rememberSaveable { mutableIntStateOf(maker.arrived) }
    LaunchedEffect(maker.arrived) { if (maker.arrived != seen) { seen = maker.arrived; list.animateScrollToItem(2) } }
    fun ask(again: Boolean) { if (maker.ready(again)) nav.withAccount("วางเทมเพลตด้วย AI") { maker.make(again) } }

    Page(
        "สร้างเทมเพลตด้วย AI",
        state = list,
        bottom = {
            maker.missing?.let { Notice(it, tone = NoticeTone.Warn) }
            CallError(maker.error)
            when {
                making -> Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).raised(Corner.pill, Palette.Card).padding(start = 20.dp, end = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Spinner(size = 22.dp)
                    Text("AI กำลังวางเทมเพลต", Modifier.weight(1f), style = Type.Base.medium)
                    PillButton("ยกเลิก", maker::stop, kind = ButtonKind.Line, size = ButtonSize.Small)
                }
                spec != null -> PillButton(if (maker.busy == TemplateMaker.Busy.Opening) "กำลังเปิด Editor" else "ลองใช้ใน Editor", { scope.launch { maker.tryOut()?.let { nav.openEditor(it) } } }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = maker.busy == null, busy = maker.busy == TemplateMaker.Busy.Opening)
                else -> {
                    PillButton("ให้ AI วางเทมเพลต", { ask(false) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                    val cost = Ai.typical?.template?.takeIf { it > 0 }
                    if (cost != null && !Session.freeAi) NumberText("ใช้ราว ${cost.whole} เครดิต", Modifier.fillMaxWidth(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
                }
            }
        },
    ) {
        item(key = "head") {
            Column(Modifier.padding(horizontal = 4.dp)) {
                Heading("เล่าไอเดีย แล้วให้ AI วางเทมเพลต", style = Type.Xl2)
                Text("ยังไม่ต้องมีฟุตเทจ AI วางช่องถ่าย ข้อความ เสียงเอฟเฟกต์ และเพลงให้ แก้ต่อใน Editor ได้ เก็บไว้ใช้เองหรือ${if (sellsHere) "ตั้งราคาขาย" else "เผยแพร่ให้คนอื่นใช้"}ก็ได้", Modifier.padding(top = 6.dp), color = Palette.N700)
            }
        }
        item(key = "idea") { Idea(maker, making) { ask(false) } }
        if (spec == null) item(key = "sample") { SampleLayout(making) }
        else {
            item(key = "made") { MadeTemplate(spec) { ask(true) } }
            item(key = "publish") {
                PublishTemplate { out -> scope.launch { maker.publish(out)?.let { nav.replace(if (out) MakeRoute.TemplateDetail(it) else AccountRoute.MyTemplates) } } }
            }
        }
    }
}

@Composable
private fun Idea(maker: TemplateMaker, making: Boolean, onAgain: () -> Unit) = EdityCard {
    Column(Modifier.alpha(if (making) 0.6f else 1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        TextArea(maker.idea, { maker.idea = it; maker.missing = null }, label = "ไอเดียของคุณ", placeholder = "เช่น รีวิวเซรั่ม 3 ขั้น เปิดด้วยปัญหาผิว ปิดด้วยราคาโปร", minLines = 3, maxLines = 8, enabled = !making)
        if (maker.spec == null) Column {
            maker.ideas.forEachIndexed { i, x ->
                if (i > 0) Hairline()
                Row(Modifier.fillMaxWidth().pressRow(enabled = !making) { maker.idea = x; maker.missing = null }.heightIn(min = 48.dp).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(x, Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
                    Icon(Glyph.Plus, size = 16.dp, tint = Palette.Muted)
                }
            }
        }
        Labelled("สัดส่วน") { Segmented(listOf("9:16" to "9:16 TikTok", "3:4" to "3:4 Lemon8"), maker.aspect, { if (!making) maker.aspect = it }) }
        Labelled("ยาวราว") { Segmented(listOf(15, 20, 30, 45).map { it to "$it วิ" }, maker.seconds, { if (!making) maker.seconds = it }) }
        if (maker.spec != null) PillButton("วางใหม่จากไอเดียนี้", onAgain, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, enabled = maker.busy == null)
    }
}

/** what comes back, shown before anything was asked */
@Composable
private fun SampleLayout(making: Boolean) = EdityCard {
    if (making) CardHead("กำลังวางช่องถ่ายทีละช่อง")
    else {
        CardHead("หน้าตาเทมเพลตที่ได้", sub = "จากไอเดีย “${TemplateMaker.ideas[0]}”")
        SampleTag(Modifier.padding(top = 8.dp))
    }
    Column(Modifier.padding(top = 8.dp).alpha(if (making) 0.45f else 1f)) {
        TemplateMaker.sample.forEachIndexed { i, (at, label, words) ->
            if (i > 0) Hairline()
            Row(Modifier.semantics(mergeDescendants = true) { }.padding(vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NumberText(at, Modifier.widthIn(min = 34.dp).alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
                Column(Modifier.weight(1f).alignByBaseline()) {
                    Text(label, style = Type.Base.medium)
                    Text(words, style = Type.Sm, color = Palette.Ink2)
                }
            }
        }
    }
    Text("ทุกช่องมีคำแนะนำว่าต้องถ่ายอะไร พร้อมเสียงเอฟเฟกต์ตรงจังหวะและเพลงประกอบ", Modifier.padding(top = 8.dp), style = Type.Sm, color = Palette.Ink2)
}
