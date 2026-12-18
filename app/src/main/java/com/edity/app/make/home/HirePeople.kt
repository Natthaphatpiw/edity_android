package com.edity.app.make.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.net.Paged
import com.edity.app.core.state.Resource
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.ChipRow
import com.edity.app.design.Loaded
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SampleTag
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.VerifiedName
import com.edity.app.design.WIDE
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.design.windowWidthDp
import com.edity.app.market.PersonName
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute

private val Kinds = listOf("beauty", "fashion", "food", "travel").map { it to Labels.marketCategories[it].orEmpty().substringBefore('/') }

@Composable
internal fun HirePeople(services: Resource<Paged<ServiceCard>>) {
    val nav = LocalNav.current
    SkyCard {
        CardHead("หาครีเอเตอร์มาทำคลิป")
        Text("ค้นตามประเภทและงบ จ่ายแล้วเงินพักไว้จนกว่างานจะผ่าน", Modifier.padding(top = 2.dp, bottom = 8.dp), style = Type.Sm, color = Palette.N700)
        ChipRow(Kinds, selected = null, onSelect = { nav.open(MarketRoute.Work(hire = true, category = it)) })
        Loaded(services, Modifier.padding(top = 6.dp)) { data ->
            data.items.take(3).forEach { s -> Person(s) { nav.open(MarketRoute.ServiceDetail(s.id)) } }
        }
        Spacer(Modifier.weight(1f))
        PillButton("จ้างครีเอเตอร์", { nav.open(MarketRoute.Work(hire = true)) }, Modifier.fillMaxWidth().padding(top = 12.dp), kind = ButtonKind.Line, size = ButtonSize.Large)
    }
}

@Composable
private fun Person(s: ServiceCard, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressRow(onClick = onClick).padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(s.creator.name, s.creator.avatar, size = 44.dp)
        Column(Modifier.weight(1f)) {
            if (windowWidthDp >= WIDE) PersonName(s.creator.name, s.creator.verified, s.creator.demo, style = Type.Row.medium)
            else Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                VerifiedName(s.creator.name, s.creator.verified, Modifier.weight(1f, fill = false), Type.Row.medium)
                if (s.creator.demo) SampleTag()
            }
            val followers = s.creator.platforms.firstOrNull()?.let { "${count(it.followers)} ผู้ติดตาม" }.orEmpty()
            Text("${Labels.marketCategories[s.category].orEmpty()} $followers".trim(), style = Type.Sm, color = Palette.N700, maxLines = 1)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text("เริ่มต้น", style = Type.Xs, color = Palette.N700)
            NumberText(baht(s.startingPrice), style = Type.Base.semibold)
        }
    }
}
