package com.edity.app.employer.campaign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Campaign
import com.edity.app.core.generated.Labels
import com.edity.app.design.Palette
import com.edity.app.design.ProgressBar
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.tabular
import com.edity.app.hub.planner.open
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.Facts

/** one campaign in a list: what it is, and how many of the people wanted are hired */
@Composable
internal fun CampaignRow(c: Campaign) {
    val nav = LocalNav.current
    val hired = c.hiredCount ?: 0.0
    Column(Modifier.fillMaxWidth().pressRow { nav.open(EmployerRoute.Campaign(c.id)) }.padding(vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(c.title, style = Type.Base.medium)
            Facts(Labels.campaignGoals[c.goal], c.payEach)
        }
        Row {
            Text("จ้างแล้ว ${hired.toInt()} จาก ${c.creatorsWanted.toInt()} คน", Modifier.weight(1f), style = Type.Sm.medium.tabular)
            Text("ในรายชื่อ ${(c.memberCount ?: 0.0).toInt()}", style = Type.Sm.tabular, color = Palette.Ink2)
        }
        ProgressBar((hired / c.creatorsWanted.coerceAtLeast(1.0)).toFloat(), label = "จ้างแล้ว")
    }
}
