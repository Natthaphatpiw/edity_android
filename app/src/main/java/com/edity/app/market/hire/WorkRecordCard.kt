package com.edity.app.market.hire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CreatorProfile
import com.edity.app.design.Avatar
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.NumberText
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.market.PersonName
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.Facts

/** How this creator has worked so far; [person] names them first, for a page that is about something else */
@Composable
internal fun WorkRecordCard(c: CreatorProfile, person: Boolean = false) {
    val nav = LocalNav.current
    EdityCard {
        if (person) Row(
            Modifier.fillMaxWidth().pressRow(label = "ดูโปรไฟล์และผลงานทั้งหมด") { nav.open(MarketRoute.CreatorDetail(c.handle)) }.padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(c.name, c.avatar, size = 52.dp)
            Column(Modifier.weight(1f)) { PersonName(c.name, c.verified, c.demo, style = Type.Lg.medium); Facts("@${c.handle}", c.city) }
            Icon(Glyph.Next, size = 18.dp, tint = Palette.N400)
        } else CardHead("การทำงานบน Edity", Modifier.padding(bottom = 4.dp))
        c.score?.let { score ->
            Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Edity Score", Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
                NumberText(score.whole, Modifier.alignByBaseline(), style = Type.Xl2.semibold)
                Text("/100", Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
            }
            Text("คิดจากรีวิว การส่งตรงเวลา และจำนวนงานที่จบบน Edity", Modifier.padding(bottom = 6.dp), style = Type.Sm, color = Palette.Ink2)
        }
        if (c.demo || c.completedOrders > 0) {
            if (c.responseHours > 0) PairRow("ตอบกลับใน", "ราว ${c.responseHours.whole} ชม.")
            PairRow("ส่งงานตรงเวลา", "${c.onTimePct.whole}%")
            PairRow("งานที่เสร็จ", "${c.completedOrders.whole} งาน")
            PairRow("ลูกค้าจ้างซ้ำ", "${c.repeatClients.whole} ราย")
            if (person && c.demo) Text("ตัวเลขของโปรไฟล์ตัวอย่าง", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Ink2)
        } else Text(
            if (person) "ยังไม่มีงานที่ทำผ่าน Edity ดูผลงานและช่องจริงในโปรไฟล์ประกอบการตัดสินใจ" else "ยังไม่มีงานที่ทำผ่าน Edity ดูผลงานและช่องจริงประกอบการตัดสินใจ",
            style = Type.Sm, color = Palette.Ink2,
        )
    }
}
