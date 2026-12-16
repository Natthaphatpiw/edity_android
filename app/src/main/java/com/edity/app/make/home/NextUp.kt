package com.edity.app.make.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlannerData
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.state.Resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Loaded
import com.edity.app.design.MoreLink
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.StartRoute
import com.edity.app.start.signupBonus
import java.time.LocalDate

/** the next three things on the planner */
@Composable
internal fun NextUp(planner: Resource<PlannerData>) {
    val nav = LocalNav.current
    val today = LocalDate.now().toString()
    EdityCard {
        CardHead("งานถัดไป") { MoreLink({ nav.open(HubRoute.Planner()) }, "แพลนเนอร์") }
        Loaded(planner, Modifier.padding(top = 6.dp)) { data ->
            val next = data.items
                .filter { i -> i.status != "posted" && i.date.let { it != null && it >= today } }
                .sortedBy { "${it.date} ${it.time ?: "99"}" }
                .take(3)
            if (next.isEmpty()) {
                Text("ยังไม่มีงานข้างหน้า ใส่วันถ่ายและวันลงโพสต์ไว้ แล้วจะขึ้นที่นี่", style = Type.Sm, color = Palette.Ink2)
                PillButton("เปิดแพลนเนอร์", { nav.open(HubRoute.Planner()) }, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.Line)
            }
            next.forEach { item -> Day(item, isToday = item.date == today) { nav.open(HubRoute.PlannerItem(item.id)) } }
        }
    }
}

@Composable
private fun Day(item: PlannerItem, isToday: Boolean, onClick: () -> Unit) {
    val date = thDate(item.date).split(" ")
    Row(Modifier.fillMaxWidth().pressRow(onClick = onClick).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.widthIn(min = 44.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            NumberText(date.first(), style = Type.Xl)
            Text(date.getOrElse(1) { "" }, style = Type.Xs, color = Palette.Ink2)
        }
        Spacer(Modifier.size(4.dp, 36.dp).background(if (isToday) Palette.Alert else if (item.kind == "job") Palette.MarkJob else Palette.MarkOwn, Corner.pill))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = Type.Row.medium, maxLines = 1)
            Text(listOfNotNull("วันนี้".takeIf { isToday }, item.time, item.brand.ifBlank { Labels.plannerStatus[item.status] }).joinToString(" "), style = Type.Sm, color = Palette.Ink2, maxLines = 1)
        }
    }
}

/** what an account gives, for somebody who has none */
@Composable
internal fun GuestCard() {
    val nav = LocalNav.current
    val bonus = signupBonus()
    EdityCard {
        CardHead(if (bonus != null) "สมัครใหม่ได้ $bonus เครดิตฟรี" else "เริ่มใช้ได้ฟรี")
        Text("บัญชีเดียวใช้ได้ทั้งตัดคลิป เก็บคลิป ลงแผนโพสต์ รับงาน และจ้างครีเอเตอร์", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Ink2)
        PillButton("สมัครสมาชิก", { nav.open(StartRoute.SignUp()) }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = ButtonKind.Line, size = ButtonSize.Large)
    }
}
