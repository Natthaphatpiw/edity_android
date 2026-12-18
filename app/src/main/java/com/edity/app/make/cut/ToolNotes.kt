package com.edity.app.make.cut

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Notice
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.raised
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import kotlinx.coroutines.delay

/** the person does not have to wait for it; [what] will be here */
@Composable
internal fun MayClose(what: String) { if (Ai.status?.resume == true) Notice("ปิดแอปไปก่อนได้ กลับมาแล้ว${what}จะรออยู่ที่นี่") }

/** A request that stopped: what happened, and a way to go on or to leave it. [asked] tells which one, when it is from an earlier time */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <Ask : Any> ToolStopped(tool: HeldTool<Ask>, modifier: Modifier = Modifier, asked: (Ask) -> String = { "" }) {
    val nav = LocalNav.current
    val s = tool.stopped ?: return
    val bad = s == ToolStop.Failed
    Column(
        modifier.fillMaxWidth().background(if (bad) Palette.BadTint else Palette.N100, Corner.field).padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp).semantics { if (bad) liveRegion = LiveRegionMode.Assertive },
        Arrangement.spacedBy(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(tool.why?.takeIf { bad && it.isNotBlank() } ?: s.title, style = Type.Sm.medium, color = if (bad) Palette.Bad else Palette.Ink)
            tool.recalled?.let(asked)?.takeIf { it.isNotBlank() }?.let { Text("ที่ขอไว้: $it", style = Type.Sm, color = Palette.Ink2, maxLines = 2) }
            Text(if (s == ToolStop.Credits && sellsHere) "เติมเครดิตแล้วทำต่อได้เลย" else s.line, style = Type.Sm, color = if (bad) Palette.Bad else Palette.Ink2)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (s == ToolStop.Credits && sellsHere) PillButton("เติมเครดิต", { nav.open(AccountRoute.Credits) }, kind = ButtonKind.Line, size = ButtonSize.Small)
            PillButton(s.action, { if (s == ToolStop.SignIn) nav.withAccount { tool.again() } else tool.again() }, kind = ButtonKind.Line, size = ButtonSize.Small)
            PillButton("ไม่ทำต่อ", tool::giveUp, kind = ButtonKind.Quiet, size = ButtonSize.Small)
        }
    }
}

/** seconds since [began], counting */
@Composable
internal fun secondsSince(began: Long): Long {
    val gone by produceState(0L, began) { while (true) { value = ((System.currentTimeMillis() - began) / 1000).coerceAtLeast(0); delay(1000) } }
    return gone
}

/** a request that is under way, with the way to stop it */
@Composable
internal fun ToolWorking(title: String, began: Long?, onStop: () -> Unit) = Row(
    Modifier.fillMaxWidth().heightIn(min = 60.dp).raised(Corner.pill, Palette.Card).padding(start = 20.dp, end = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Spinner(size = 22.dp)
    Column(Modifier.weight(1f)) {
        Text(title, style = Type.Base.medium)
        if (began != null) NumberText("ผ่านไป ${secondsSince(began)} วินาที", style = Type.Sm, color = Palette.Ink2)
    }
    PillButton("ยกเลิก", onStop, kind = ButtonKind.Line, size = ButtonSize.Small)
}
