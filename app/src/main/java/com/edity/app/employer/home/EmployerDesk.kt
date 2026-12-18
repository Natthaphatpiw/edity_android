package com.edity.app.employer.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.Waiting
import com.edity.app.core.generated.Campaign
import com.edity.app.core.generated.EmployerOverview
import com.edity.app.core.generated.EmployerProfile
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderCounts
import com.edity.app.core.generated.OrderStatuss
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.await
import com.edity.app.core.state.Ask
import com.edity.app.core.state.Changes
import com.edity.app.core.state.Rows
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.MoreLink
import com.edity.app.design.Page
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.loaded
import com.edity.app.employer.campaign.CampaignRow
import com.edity.app.employer.campaign.ended
import com.edity.app.employer.campaign.name
import com.edity.app.employer.campaignsPage
import com.edity.app.employer.find.BriefBox
import com.edity.app.employer.ordersIBuy
import com.edity.app.hub.me.waiting
import com.edity.app.hub.planner.mine
import com.edity.app.hub.planner.open
import com.edity.app.market.order.employerNext
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Route
import com.edity.app.safety.Notices
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** What the first screen reads. A part that could not be read leaves the others standing. [orders] are the first that wait for the employer; null: they did not load, the overview's count still says that work is waiting */
internal class DeskFacts(val overview: EmployerOverview, val campaigns: Rows<Campaign, Int>, val orders: Rows<Order, OrderCounts>?)

private suspend fun loadDesk(): DeskFacts = coroutineScope {
    val campaigns = async { try { campaignsPage(Ask(), open = true) } catch (_: ApiException) { Rows(emptyList(), 0, null, 0) } }
    val orders = async { try { ordersIBuy(Ask(limit = Shown), "waiting") } catch (_: ApiException) { null } }
    val overview = Api.get<EmployerOverview>("/v1/employer/overview")
    DeskFacts(overview, campaigns.await(), orders.await())
}

private class DeskLine(val id: String, val icon: DuoIcon, val title: String, val text: String, val to: Route, val count: Int = 0)

private const val Shown = 4

/** what the work is waiting on the employer for, most pressing first */
private fun DeskFacts.waiting(): List<DeskLine> = buildList {
    if (orders != null) {
        orders.items.forEach { o ->
            val icon = when (o.status) { OrderStatuss.AWAITING_PAYMENT -> DuoIcon.Wallet; OrderStatuss.DRAFT_SUBMITTED -> DuoIcon.Play; OrderStatuss.POSTED -> DuoIcon.Screen; else -> DuoIcon.Box }
            add(DeskLine(o.id, icon, "${o.title} กับ ${o.creatorName}", o.employerNext.text, MarketRoute.OrderRoom(o.id)))
        }
        if (orders.total > orders.items.size) add(DeskLine("more", DuoIcon.Receipt, "ออเดอร์อื่นที่รอคุณ", "รอชำระ ตรวจร่าง หรือยืนยันโพสต์", EmployerRoute.EmployerOrders, orders.total - orders.items.size))
    } else if (overview.ordersToDo > 0) add(DeskLine("orders", DuoIcon.Receipt, "ออเดอร์รอคุณ", "รอชำระ ตรวจร่าง หรือยืนยันโพสต์ งานจะเดินต่อเมื่อคุณตอบ", EmployerRoute.EmployerOrders, overview.ordersToDo.toInt()))
    if (overview.proposalsNew > 0) add(DeskLine("offers", DuoIcon.Chat, "ข้อเสนอใหม่", "ครีเอเตอร์บอกราคาและวันส่งงานมาแล้ว เลือกคนที่ชอบได้เลย", EmployerRoute.MyJobs, overview.proposalsNew.toInt()))
    campaigns.items.filter { (it.memberCount ?: 0.0) > 0 && (it.hiredCount ?: 0.0) == 0.0 }.forEach {
        add(DeskLine(it.id, DuoIcon.Users, "“${it.title}” ยังไม่ได้จ้างใคร", "มีครีเอเตอร์ในรายชื่อ ${(it.memberCount ?: 0.0).toInt()} คน เปิดดูว่าใครพร้อมรับงานแล้ว", EmployerRoute.Campaign(it.id)))
    }
}

/** every visit after the first: what waits, what is running, then the ways to find people */
@Composable
internal fun EmployerDesk(employer: EmployerProfile) {
    val nav = LocalNav.current
    val changes = Changes["orders"] + Changes["jobs"] + Changes["campaigns"] + Changes["saved"]
    val desk = resource("desk") { loadDesk() }
    var seen by rememberSaveable { mutableIntStateOf(changes) }
    LaunchedEffect(changes) { if (changes != seen) { seen = changes; desk.reload() } }
    val lines = desk.data?.waiting().orEmpty()
    val running = desk.data?.campaigns?.items.orEmpty()

    Page(
        employer.name.ifEmpty { "สำหรับนายจ้าง" }, onRefresh = { coroutineScope { launch { Waiting.refresh(now = true) }; desk.refresh() } },
        actions = { RoundIconButton("หาครีเอเตอร์", { nav.open(EmployerRoute.Find) }, icon = DuoIcon.Search) },
    ) {
        if (Waiting.notices > 0) item("notices") { Notices() }
        loaded(desk, { EdityCard { SkeletonRows(3) } }) {
            if (lines.isNotEmpty()) item("todo") {
                EdityCard {
                    CardHead("รอคุณอยู่", action = if ((it.orders?.extra?.buying ?: 0.0) == 0.0) null else ({ MoreLink({ nav.open(EmployerRoute.EmployerOrders) }, "ออเดอร์ทั้งหมด") }))
                    lines.forEachIndexed { i, l -> key(l.id) { if (i > 0) Hairline(); ListRow(l.title, sub = l.text, icon = l.icon, badge = l.count, onClick = { nav.open(l.to) }) } }
                }
            }
            if (running.isNotEmpty()) item("campaigns") {
                EdityCard {
                    CardHead("แคมเปญที่เปิดอยู่") { MoreLink({ nav.open(EmployerRoute.Campaigns) }) }
                    running.forEachIndexed { i, c -> key(c.id) { if (i > 0) Hairline(); CampaignRow(c) } }
                }
            }
        }
        item("brief") {
            EdityCard {
                CardHead(if (lines.isEmpty() && running.isEmpty()) "เริ่มจากเล่าว่าอยากได้คลิปแบบไหน" else "หาครีเอเตอร์คนต่อไป", sub = "AI เลือกครีเอเตอร์ให้ไม่เกิน 5 คน พร้อมเหตุผล")
                BriefBox(Modifier.padding(top = 14.dp))
            }
        }
        item("ways") {
            EdityCard {
                CardHead("จ้างแบบอื่น")
                ListRow("ลงประกาศรอข้อเสนอ", icon = DuoIcon.Megaphone, onClick = { nav.open(MarketRoute.JobNew()) })
                Hairline()
                ListRow("จ้างหลายคนในแคมเปญเดียว", icon = DuoIcon.Users, onClick = { nav.open(EmployerRoute.CampaignNew()) })
                Hairline()
                ListRow("ซื้อคลิปเหมาเป็นแพ็ก", icon = DuoIcon.Layers, onClick = { nav.open(EmployerRoute.Packs) })
            }
        }
        item("manage") {
            val o = desk.data?.overview
            EdityCard {
                CardHead("ดูแลงาน")
                Manage("ออเดอร์", o?.ordersActive, "รายการที่กำลังเดินอยู่", EmployerRoute.EmployerOrders)
                Manage("ประกาศงาน", o?.jobsOpen, "ประกาศที่เปิดรับข้อเสนอ", EmployerRoute.MyJobs)
                Manage("แคมเปญ", desk.data?.campaigns?.total?.toDouble(), "แคมเปญที่เปิดอยู่", EmployerRoute.Campaigns)
                Manage("ครีเอเตอร์ที่เก็บไว้", o?.saved, "คน", EmployerRoute.Saved)
                Manage("แพ็กเกจ", null, "", EmployerRoute.EmployerPlan)
                ListRow("ข้อมูลนายจ้าง", onClick = { nav.open(EmployerRoute.EmployerProfile) })
            }
        }
    }
}

/** another screen of this area, with what it holds now */
@Composable
private fun Manage(title: String, n: Double?, unit: String, to: Route) {
    val nav = LocalNav.current
    ListRow(title, sub = if (n != null && n > 0) "${n.toInt()} $unit" else null, onClick = { nav.open(to) })
    Hairline()
}
