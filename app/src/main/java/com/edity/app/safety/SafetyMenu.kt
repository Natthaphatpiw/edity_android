package com.edity.app.safety

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.press
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Nav

private const val More = "ตัวเลือกเพิ่มเติม"

private fun Nav.report(what: Reportable, person: OtherPerson?, onBlocked: () -> Unit) = withAccount("รายงานเรื่องนี้ให้ทีมงานตรวจ") { SafetyDesk.report(what, person, onBlocked) }

/**
 * "รายงาน" and "บล็อก" on a person, a job, a service or a chat: one menu, the same two lines everywhere.
 *
 * [label] is the line of the menu, "รายงานบริการนี้". [person] is null where there is nobody to block (a sample profile).
 * [raised]: the round button of a page's bar; false for the dots inside a card. [more] goes before the two, where the bar has
 * no room for a button of its own.
 */
@Composable
fun SafetyMenu(what: Reportable, label: String, person: OtherPerson?, modifier: Modifier = Modifier, raised: Boolean = true, more: List<MenuItem> = emptyList(), onBlocked: () -> Unit = {}) {
    val nav = LocalNav.current
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        if (raised) RoundIconButton(More, { open = true }, glyph = Glyph.More)
        else Dots { open = true }
        Menu(open, { open = false }, more + listOfNotNull(
            MenuItem(label, glyph = Glyph.Flag) { nav.report(what, person, onBlocked) },
            person?.let { MenuItem("บล็อก ${it.name}", glyph = Glyph.Ban) { nav.withAccount("บล็อกผู้ใช้คนนี้") { SafetyDesk.block(it, onBlocked) } } },
        ))
    }
}

/** the dots end where the words of the card end: their room to press reaches past the edge */
internal fun Modifier.pastEdge() = layout { m, c ->
    val p = m.measure(c)
    layout((p.width - 12.dp.roundToPx()).coerceAtLeast(0), p.height) { p.place(0, 0) }
}

@Composable
private fun Dots(onClick: () -> Unit) = Box(
    Modifier.press(Corner.pill, onClick = onClick).semantics { contentDescription = More }.size(48.dp), contentAlignment = Alignment.Center,
) { Icon(Glyph.More, size = 22.dp, tint = Palette.Ink2) }

/** The small flag beside one thing in a list: a message, a review */
@Composable
fun ReportFlag(what: Reportable, label: String, modifier: Modifier = Modifier, person: OtherPerson? = null, onBlocked: () -> Unit = {}) {
    val nav = LocalNav.current
    Box(
        modifier.press(Corner.pill) { nav.report(what, person, onBlocked) }.semantics { contentDescription = label }.size(48.dp), contentAlignment = Alignment.Center,
    ) { Icon(Glyph.Flag, size = 18.dp, tint = Palette.Ink2) }
}
