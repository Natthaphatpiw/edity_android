package com.edity.app.hub.me

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.hub.planner.open
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Route

class MeTool(val title: String, val icon: DuoIcon, val to: Route)

/** Creator Hub, in the order of the website's menu */
val CreatorTools = listOf(
    MeTool("แพลนเนอร์", DuoIcon.Calendar, HubRoute.Planner()),
    MeTool("งานที่ส่งมา", DuoIcon.Deal, HubRoute.Deals),
    MeTool("คลังวิดีโอ", DuoIcon.Folder, HubRoute.Videos),
    MeTool("ผลงาน", DuoIcon.Star, HubRoute.Portfolio()),
    MeTool("สถิติช่อง", DuoIcon.Stats, HubRoute.Channel),
    MeTool("โปรไฟล์", DuoIcon.User, HubRoute.HubProfile),
    MeTool("บริการ", DuoIcon.Store, HubRoute.Services),
    MeTool("มีเดียคิท", DuoIcon.Card, HubRoute.HubMediaKit),
    MeTool("การเงิน", DuoIcon.Coin, HubRoute.Finance),
    MeTool("ลิงก์ตรวจคลิป", DuoIcon.ChatCheck, HubRoute.ReviewLinks),
    MeTool("แพ็กเกจ", DuoIcon.Crown, HubRoute.HubPlan),
)

val EmployerTools = listOf(
    MeTool("หาครีเอเตอร์", DuoIcon.Search, EmployerRoute.Find),
    MeTool("ประกาศงาน", DuoIcon.Megaphone, EmployerRoute.MyJobs),
    MeTool("แคมเปญ", DuoIcon.Target, EmployerRoute.Campaigns),
    MeTool("ออเดอร์", DuoIcon.Receipt, EmployerRoute.EmployerOrders),
    MeTool("แพ็กคลิป", DuoIcon.Layers, EmployerRoute.Packs),
    MeTool("ที่เก็บไว้", DuoIcon.Star, EmployerRoute.Saved),
    MeTool("ข้อมูลร้าน", DuoIcon.Store, EmployerRoute.EmployerProfile),
    MeTool("แพ็กเกจ", DuoIcon.Crown, EmployerRoute.EmployerPlan),
)

/** the tools of one side on one card, four in a row, fewer when the letters are large */
@Composable
internal fun MeToolCard(title: String, tools: List<MeTool>, more: (@Composable () -> Unit)? = null) {
    val nav = LocalNav.current
    val across = if (LocalDensity.current.fontScale > 1.2f) 3 else 4
    EdityCard(padding = PaddingValues(top = 16.dp, bottom = 8.dp)) {
        CardHead(title, Modifier.padding(horizontal = 18.dp), action = more)
        Column(Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
            tools.chunked(across).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { t ->
                        Column(
                            Modifier.weight(1f).press(Corner.inner) { nav.open(t.to) }.heightIn(min = 88.dp).padding(horizontal = 2.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Duo(t.icon, size = 30.dp)
                            Text(t.title, style = Type.Sm.copy(lineBreak = LineBreak.Heading), align = TextAlign.Center)
                        }
                    }
                    repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
