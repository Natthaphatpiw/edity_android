package com.edity.app.make.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Heading
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.MarketRoute

/** the question of the day, and the two things most people come for */
@Composable
internal fun Hero() {
    val nav = LocalNav.current
    Column {
        Question()
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(DuoIcon.Scissors, "ตัดคลิป", "เริ่มใหม่") { nav.open(MakeRoute.Studio()) }
            Tile(DuoIcon.Briefcase, "หางาน", "จากแบรนด์") { nav.open(MarketRoute.Work()) }
        }
    }
}

@Composable
internal fun Question() = Column(Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 18.dp)) {
    Heading("วันนี้ตัดคลิปอะไรดี", style = Type.Xl3)
    Text("ใส่คลิปแล้วกดตัด หรือเลือกเครื่องมือด้านล่าง", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.N700)
}

@Composable
private fun RowScope.Tile(icon: DuoIcon, title: String, sub: String, onClick: () -> Unit) {
    EdityCard(Modifier.weight(1f).fillMaxHeight(), onClick = onClick, padding = PaddingValues(horizontal = 16.dp, vertical = 18.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Duo(icon, size = 30.dp)
            Column {
                Text(title, style = Type.Lg.semibold)
                Text(sub, style = Type.Sm, color = Palette.Ink2)
            }
        }
    }
}
