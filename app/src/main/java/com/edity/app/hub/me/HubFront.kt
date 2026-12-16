package com.edity.app.hub.me

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.fileSize
import com.edity.app.core.format.number
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.HubOverview
import com.edity.app.core.generated.PlanIds
import com.edity.app.core.generated.PlanState
import com.edity.app.core.upload.text
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.ListRow
import com.edity.app.design.MoreLink
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Skeleton
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.tabular
import com.edity.app.hub.planner.PlannerSums
import com.edity.app.hub.planner.open
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Route

/** the month's money on the hub's one sky card */
@Composable
internal fun HubMonth(sums: PlannerSums?, onOpen: () -> Unit) = SkyCard {
    CardHead("รายรับเดือนนี้") { MoreLink(onOpen, "การเงิน") }
    if (sums == null) Skeleton(Modifier.padding(vertical = 10.dp).size(170.dp, 34.dp))
    else {
        NumberText(baht(sums.paidTotal), Modifier.padding(top = 4.dp), style = Type.Xl3)
        Text(if (sums.waitingTotal > 0) "รอรับอีก ${baht(sums.waitingTotal)}" else "ไม่มียอดที่รอรับ", style = Type.Base.medium.tabular)
    }
    Text("นับจากแพลนเนอร์และออเดอร์บน Edity", Modifier.padding(top = 2.dp), style = Type.Sm, color = Palette.N700)
}

/** how the profile, the services and the plan stand now */
@Composable
internal fun HubStanding(o: HubOverview, plan: PlanState?) {
    val nav = LocalNav.current
    val handle = o.profile.handle?.ifEmpty { null }
    val open = o.profile.status == "published"
    EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 6.dp)) {
        if (o.profile.status != "none") {
            ListRow("โปรไฟล์", sub = if (open) "นายจ้างค้นเจอได้" else "ฉบับร่าง ยังไม่มีใครเห็น", icon = DuoIcon.User, onClick = { nav.open(HubRoute.HubProfile) })
            if (open && handle != null) LinkButton("ดูแบบที่นายจ้างเห็น", { nav.open(MarketRoute.CreatorDetail(handle)) }, Modifier.offset(x = (-8).dp))
            Hairline()
            ListRow("บริการที่เปิดขาย ${o.services.published.toInt()} รายการ", sub = if (o.services.draft > 0) "ฉบับร่าง ${o.services.draft.toInt()}" else null, icon = DuoIcon.Store, onClick = { nav.open(HubRoute.Services) })
        }
        if (plan != null) {
            val pro = plan.plan == PlanIds.PRO
            val offer = plan.plans["pro"]
            if (o.profile.status != "none") Hairline()
            ListRow(
                "แพ็กเกจ" + (if (pro) " Pro" else "ฟรี") + plan.until?.ifEmpty { null }?.let { " ถึง ${thDate(it)}" }.orEmpty(),
                sub = if (pro) "คลังวิดีโอใช้ไป ${fileSize(plan.storage.usedBytes)} จาก ${fileSize(plan.storage.limitBytes)}" else offer?.let { "คลังวิดีโอ ${fileSize(it.storageBytes)} และเครดิต ${number(it.monthlyCredits)} ทุกเดือน อยู่ใน Pro" },
                icon = DuoIcon.Crown, onClick = { nav.open(HubRoute.HubPlan) },
            )
        }
    }
}

private class Stop(val title: String, val text: String, val to: Route)

private val Stops = listOf(
    Stop("ตัดคลิป", "ให้ AI ตัด แล้วเก็บเข้าคลัง", MakeRoute.Studio()),
    Stop("ส่งให้ตรวจ", "ลูกค้าปักคอมเมนต์ในคลิป", HubRoute.Videos),
    Stop("เก็บเงิน", "ใบแจ้งหนี้และยอดค้างจ่าย", HubRoute.Finance),
    Stop("ได้งานต่อ", "ส่งมีเดียคิทให้แบรนด์", HubRoute.HubMediaKit),
)

/** the route one clip takes: stops on a line, because each leads to the next */
@Composable
internal fun ClipPath() {
    val nav = LocalNav.current
    EdityCard {
        CardHead("หนึ่งคลิปตั้งแต่ตัดจนได้งานต่อ", Modifier.padding(bottom = 6.dp))
        Stops.forEachIndexed { i, s ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).pressRow { nav.open(s.to) }, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.width(12.dp).fillMaxHeight()) {
                    if (i < Stops.lastIndex) Spacer(Modifier.align(Alignment.TopCenter).padding(top = 18.dp).width(2.dp).fillMaxHeight().background(Palette.N200))
                    if (i > 0) Spacer(Modifier.align(Alignment.TopCenter).width(2.dp).height(18.dp).background(Palette.N200))
                    Spacer(Modifier.padding(top = 16.dp).size(12.dp).background(Palette.Card, Corner.pill).border(3.dp, Palette.Ink, Corner.pill))
                }
                Column(Modifier.weight(1f).heightIn(min = 56.dp).padding(vertical = 10.dp)) {
                    Text(s.title, style = Type.Base.medium)
                    Text(s.text, style = Type.Sm, color = Palette.Ink2)
                }
                Icon(Glyph.Next, Modifier.align(Alignment.CenterVertically), size = 16.dp, tint = Palette.N400)
            }
        }
    }
}
