package com.edity.app.make.studio

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.ClarifyQuestion
import com.edity.app.design.ButtonKind
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Ground
import com.edity.app.design.Icon
import com.edity.app.design.LocalGround
import com.edity.app.design.Motion
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.make.cut.CutQuestions
import com.edity.app.make.cut.withoutPictographs
import kotlinx.coroutines.delay

/** one question: its line with the answer while folded, its choices while [open] */
@Composable
internal fun QuestionCard(q: CutQuestions, one: ClarifyQuestion, number: Int, open: Boolean, seen: Boolean, onTurn: () -> Unit, onNext: (() -> Unit)?) {
    val view = remember { BringIntoViewRequester() }
    // the cards above fold away: the one that was opened stays in view
    LaunchedEffect(open) { if (open && number > 1) { delay(Motion.NORMAL + 40L); view.bringIntoView() } }
    Column(Modifier.fillMaxWidth().bringIntoViewRequester(view).background(Palette.N100, Corner.inner).animateContentSize(Motion.normal())) {
        Row(
            Modifier.fillMaxWidth().press(Corner.inner, label = if (open) "พับคำถาม" else "เปิดคำถาม", onClick = onTurn).heightIn(min = 60.dp).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = if (open) Alignment.Top else Alignment.CenterVertically,
        ) {
            val done = seen && !open
            Box(Modifier.size(30.dp).background(if (done) Palette.NoteSky else Palette.Ink, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
                if (done) Icon(Glyph.Check, size = 16.dp, tint = Palette.SkyInk, weight = 3f) else NumberText("$number", style = Type.Sm.semibold, color = Palette.Card)
            }
            Column(Modifier.weight(1f)) {
                Text(withoutPictographs(one.question), style = if (open) Type.Lg.semibold else Type.Base.medium)
                if (!open) Text(q.said(one), style = Type.Sm, color = Palette.Ink2, maxLines = 1)
                if (open && one.hint.isNotBlank()) Text(withoutPictographs(one.hint), style = Type.Sm, color = Palette.Ink2)
                if (open && one.inputType == "multi") Text("เลือกได้หลายข้อ", style = Type.Sm.medium, color = Palette.SkyDeep)
            }
            if (!open) Icon(Glyph.Down, size = 18.dp, tint = Palette.Muted)
        }
        if (open) Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CompositionLocalProvider(LocalGround provides Ground.Desk) {
                QuestionAnswer(q, one)
                if (onNext != null) PillButton("ข้อต่อไป", onNext, kind = ButtonKind.Line)
            }
        }
    }
}
