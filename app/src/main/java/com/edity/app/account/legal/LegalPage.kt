package com.edity.app.account.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.edity.app.core.upload.text
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.ListRow
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Text
import com.edity.app.market.fees
import com.edity.app.market.order.path
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Route
import kotlinx.coroutines.launch

/** one part of a long text: its heading, then paragraphs ([LegalText]) and lists ([LegalPoints]). **bold** and [words](/path) are read */
internal class LegalPart(val title: String, vararg val blocks: LegalBlock)
internal sealed interface LegalBlock
internal class LegalText(val text: String) : LegalBlock
internal class LegalPoints(vararg val points: String) : LegalBlock

@Composable
fun TermsScreen() = LegalPage("ข้อตกลงการใช้งาน", TermsLead, termsText(fees()), "นโยบายความเป็นส่วนตัว", AccountRoute.Privacy)

@Composable
fun PrivacyScreen() = LegalPage("นโยบายความเป็นส่วนตัว", PrivacyLead, privacyText(), "ข้อตกลงการใช้งาน", AccountRoute.Terms)

/** A long text in parts, with the list of its parts to jump to */
@Composable
private fun LegalPage(title: String, lead: String, parts: List<LegalPart>, other: String, otherRoute: Route) {
    val nav = LocalNav.current
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var contents by rememberSaveable { mutableStateOf(false) }
    Page(title, state = list, actions = { RoundIconButton("หัวข้อในหน้านี้", { contents = true }, icon = DuoIcon.Checklist) }) {
        item(key = "lead") { Text(lead, Modifier.padding(horizontal = 4.dp), color = Palette.N700) }
        parts.forEach { p ->
            item(key = p.title) {
                EdityCard {
                    Heading(p.title)
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { p.blocks.forEach { Block(it) } }
                }
            }
        }
        item(key = "other") { PillButton("อ่านต่อ: $other", { nav.open(otherRoute) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large) }
    }
    BottomSheet(contents, { contents = false }, "หัวข้อในหน้านี้") {
        parts.forEachIndexed { i, p ->
            if (i > 0) Hairline()
            ListRow(p.title, chevron = false, onClick = { contents = false; scope.launch { list.animateScrollToItem(i + 1) } })
        }
    }
}

@Composable
private fun Block(b: LegalBlock) = when (b) {
    is LegalText -> SelectionContainer { Text(words(b.text)) }
    is LegalPoints -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        b.points.forEach { t ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.padding(top = 12.dp).size(10.dp, 2.dp).background(Palette.N400, Corner.pill))
                SelectionContainer(Modifier.weight(1f)) { Text(words(t)) }
            }
        }
    }
}

private val Marks = Regex("""\*\*(.+?)\*\*|\[(.+?)]\((.+?)\)""")

@Composable
private fun words(text: String): AnnotatedString {
    val nav = LocalNav.current
    return buildAnnotatedString {
        var at = 0
        Marks.findAll(text).forEach { m ->
            append(text.substring(at, m.range.first))
            val (bold, label, path) = m.destructured
            if (bold.isNotEmpty()) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(bold) }
            else withLink(LinkAnnotation.Clickable(path, TextLinkStyles(SpanStyle(Palette.SkyDeep, fontWeight = FontWeight.Medium))) { Screens[path]?.let(nav::open) }) { append(label) }
            at = m.range.last + 1
        }
        append(text.substring(at))
    }
}

/** the pages of the website the texts point to, as screens */
private val Screens = mapOf(
    "/privacy" to AccountRoute.Privacy, "/account#credits" to AccountRoute.Credits, "/account#memory" to AccountRoute.Memory,
    "/account/settings/account" to AccountRoute.Settings, "/account/settings/security" to AccountRoute.DeleteAccount,
)
