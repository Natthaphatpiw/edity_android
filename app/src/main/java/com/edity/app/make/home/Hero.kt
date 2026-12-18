package com.edity.app.make.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Heading
import com.edity.app.design.Palette
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.MarketRoute

/** the question of the day, with น้อง Edity standing behind the two tiles */
@Composable
internal fun Hero() {
    val nav = LocalNav.current
    // large system text needs the room more than the star does
    val star = if (LocalDensity.current.fontScale > 1.15f) 122.dp else 176.dp
    Box {
        Star(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = if (star > 130.dp) 2.dp else 48.dp), size = star)
        Column {
            Column(Modifier.heightIn(min = 156.dp).padding(start = 8.dp, end = star - 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.Center) {
                Heading("วันนี้ตัดคลิป\nอะไรดี", style = Type.Xl3)
                Text("ใส่คลิปแล้วกดตัด หรือเลือกเครื่องมือด้านล่าง", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.N700)
            }
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile(DuoIcon.Scissors, "ตัดคลิป", "เริ่มใหม่") { nav.open(MakeRoute.Studio()) }
                Tile(DuoIcon.Briefcase, "หางาน", "จากแบรนด์") { nav.open(MarketRoute.Work()) }
            }
        }
    }
}

/** the same on a wide page, where it has one line and the star stands elsewhere */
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
