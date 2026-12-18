package com.edity.app.make.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.core.generated.ClipTemplate
import com.edity.app.core.net.Paged
import com.edity.app.core.state.Resource
import com.edity.app.design.Corner
import com.edity.app.design.Loaded
import com.edity.app.design.MoreLink
import com.edity.app.design.NetImage
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.SampleTag
import com.edity.app.design.SectionHead
import com.edity.app.design.SideScroll
import com.edity.app.design.Skeleton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.make.templates.byEdity
import com.edity.app.make.templates.sample
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.safety.RemovedTag
import com.edity.app.safety.dimmed
import com.edity.app.safety.removed

@Composable
internal fun TemplateRack(templates: Resource<Paged<ClipTemplate>>) {
    val nav = LocalNav.current
    Column {
        SectionHead("หยิบเทมเพลตไปใช้") { MoreLink({ nav.open(MakeRoute.Templates()) }) }
        Loaded(templates, Modifier.padding(top = 4.dp), skeleton = { Skeleton(Modifier.fillMaxWidth().height(250.dp)) }) { data ->
            SideScroll { items(onePerKind(data.items, 6), key = { it.id }) { t -> TemplateTile(t, Modifier.width(142.dp)) { nav.open(MakeRoute.TemplateDetail(t.id)) } } }
        }
    }
}

/** a template as it stands on a shelf. The covers carry words of their own, so nothing is printed over them */
@Composable
fun TemplateTile(t: ClipTemplate, modifier: Modifier = Modifier, owned: Boolean = false, onClick: () -> Unit) {
    Column(modifier.press(Corner.field, onClick = onClick)) {
        NetImage(t.cover, Modifier.fillMaxWidth().aspectRatio(9f / 16f).dimmed(t.removed), shape = Corner.field, fill = Palette.N200)
        Text(t.title, Modifier.padding(top = 8.dp), style = Type.Row.medium, maxLines = 1)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            NumberText("${t.slotCount.whole} ช่อง ${t.duration.whole} วินาที", style = Type.Sm, color = Palette.Ink2)
            if (t.price <= 0 && !t.removed) Text("ฟรี", style = Type.Sm, color = Palette.Ink2)
        }
        if (t.removed) RemovedTag()
        else if (t.price > 0) NumberText(if (owned) "ปลดล็อกแล้ว" else "${(t.creditPrice ?: 12.0).whole} เครดิต", style = Type.Sm.medium)
        if (!t.byEdity) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("@${t.author.handle}", Modifier.weight(1f, fill = false), style = Type.Xs, color = Palette.Ink2, maxLines = 1)
            if (t.sample) SampleTag()
        }
    }
}

/** Edity's own first styles are all shown on one and the same take */
internal val SameTake = Regex("/tpl/(capcut|cinema|full|glitch|meme|minimal|paper|podcast|punch|scrapbook|tutor)\\.")

/** the first template of each kind, then the others, with at most one cover of the shared take up front (src/lib/templates/mix.ts) */
internal fun onePerKind(all: List<ClipTemplate>, n: Int): List<ClipTemplate> {
    val kinds = HashSet<String>()
    var shown = false
    val first = all.filter { t ->
        val same = SameTake.containsMatchIn(t.cover)
        if (t.category in kinds || same && shown) return@filter false
        shown = shown || same
        kinds += t.category
        true
    }
    return (first + (all - first.toSet())).take(n)
}
