package com.edity.app.market.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.PaymentCatalog
import com.edity.app.core.net.Api
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.Icon
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.SectionHead
import com.edity.app.design.Skeleton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold

/** The short page behind "วิธีใช้และราคา": what it is, a sample of it at work, the steps in order, today's prices from the server, and where to begin */
@Composable
internal fun AboutPage(
    title: String, headline: String, lead: String, how: String, steps: List<Pair<String, String>>,
    sample: @Composable () -> Unit,
    bottom: @Composable ColumnScope.() -> Unit,
    prices: LazyListScope.(PaymentCatalog) -> Unit,
) {
    val catalog = resource("about catalog") { Api.get<PaymentCatalog>("/v1/payments/catalog") }
    Page(title, bottom = bottom, onRefresh = catalog::refresh) {
        item(key = "headline") {
            Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Heading(headline, style = Type.Xl3)
                Text(lead, style = Type.Lg, color = Palette.N700)
            }
        }
        item(key = "sample") { sample() }
        item(key = "steps") { EdityCard { CardHead(how, Modifier.padding(bottom = 14.dp)); Steps(steps) } }
        item(key = "prices") {
            SectionHead("ราคา")
            Text("เริ่มได้โดยไม่ต้องสมัครแพ็กเกจ", Modifier.padding(horizontal = 4.dp), color = Palette.Ink2)
        }
        loaded(catalog, skeleton = { Skeleton(Modifier.fillMaxWidth().height(240.dp), Corner.card) }) { prices(it) }
    }
}

/** numbers down the left with a line through them: this is one road, not a list of features */
@Composable
private fun Steps(steps: List<Pair<String, String>>) {
    steps.forEachIndexed { i, (name, text) ->
        val last = i == steps.lastIndex
        Row(Modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(30.dp).background(Palette.NoteSky, Corner.pill), contentAlignment = Alignment.Center) { NumberText("${i + 1}", style = Type.Sm.semibold, color = Palette.SkyInk) }
                if (!last) Spacer(Modifier.width(2.dp).weight(1f).background(Palette.N200))
            }
            Column(Modifier.weight(1f).padding(top = 2.dp, bottom = if (last) 0.dp else 18.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = Type.Base.medium)
                Text(text, style = Type.Sm, color = Palette.Ink2)
            }
        }
    }
}

/** one thing that can be bought: what it is, what is in it, its price; a tap shows more */
@Composable
internal fun PriceLink(name: String, price: String, what: String, per: String? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressRow(onClick = onClick).padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(name, Modifier.padding(end = 10.dp), style = Type.Base.medium)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    NumberText(price, Modifier.alignByBaseline(), style = Type.Lg.semibold)
                    if (per != null) Text(per, Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
                }
            }
            Text(what, style = Type.Sm, color = Palette.Ink2)
        }
        Icon(Glyph.Next, size = 18.dp, tint = Palette.N400)
    }
}
