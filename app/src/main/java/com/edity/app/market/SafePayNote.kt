package com.edity.app.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Heading
import com.edity.app.design.NumberText
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold

/** how the money moves when someone is hired here */
@Composable
internal fun SafePayNote(modifier: Modifier = Modifier) {
    val f = fees()
    SkyCard(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Duo(DuoIcon.Shield, size = 22.dp)
            Heading("Safe Pay")
        }
        NumberedLines(
            listOf(
                "นายจ้างจ่ายราคาแพ็กเกจบวกค่าบริการ ${pct(f.buyerPct)}",
                "เงินพักไว้กับ Edity ระหว่างทำงาน",
                "ไม่ตอบร่างภายใน ${f.autoApproveHours.whole} ชม. ระบบอนุมัติให้",
                "ครีเอเตอร์ได้เงินหลังโพสต์จริง หักค่าบริการ ${pct(f.creatorPct)}",
            ),
            Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
internal fun NumberedLines(lines: List<String>, modifier: Modifier = Modifier, style: TextStyle = Type.Sm, gap: Dp = 8.dp) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        lines.forEachIndexed { i, line ->
            Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberText("${i + 1}", Modifier.widthIn(min = 12.dp), style = style.semibold)
                Text(line, Modifier.weight(1f), style = style)
            }
        }
    }
}
