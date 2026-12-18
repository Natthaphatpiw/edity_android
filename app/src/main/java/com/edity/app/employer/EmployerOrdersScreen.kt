package com.edity.app.employer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderStatuss
import com.edity.app.core.state.Ask
import com.edity.app.core.state.pages
import com.edity.app.core.upload.text
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.moreRows
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.hub.planner.done
import com.edity.app.hub.planner.mine
import com.edity.app.hub.planner.open
import com.edity.app.market.Fees
import com.edity.app.market.fees
import com.edity.app.market.order.employerNext
import com.edity.app.market.order.ordersPage
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.Facts

/** the same account can also be the creator of other orders; those live in Creator Hub. What waits for the employer comes first, what is over last */
internal suspend fun ordersIBuy(ask: Ask, state: String? = null) = ordersPage(ask, "side" to "buyer", "state" to state, "sort" to "turn")

/** what the employer pays in all */
internal val Order.employerTotal get() = price + buyerFee + if (editableHandoff == true) Fees.now.editableHandoffThb else 0.0

/** orders this account pays for, grouped by whose move it is */
@Composable
fun EmployerOrdersScreen() {
    val nav = LocalNav.current
    val list = pages("orders i buy", key = Order::id, on = "orders") { ordersIBuy(it) }
    fees()
    Page("ออเดอร์", onRefresh = { list.refresh() }) {
        loaded(list, { EdityCard { SkeletonRows(5) } }) { (orders, _, _, counts) ->
            if (orders.isEmpty()) item("empty") {
                EdityCard { EmptyState("ยังไม่มีออเดอร์", text = "ออเดอร์เกิดขึ้นเมื่อคุณรับข้อเสนอจากประกาศงาน หรือจ้างแพ็กเกจจากหน้าโปรไฟล์ครีเอเตอร์", icon = DuoIcon.Receipt, action = "หาครีเอเตอร์", onAction = { nav.open(EmployerRoute.Find) }) }
            } else {
                val mine = orders.filter { it.employerNext.mine }
                item("head") { Text("งานที่คุณจ้างครีเอเตอร์ เงินพักไว้ที่ Safe Pay จนงานเสร็จตามที่ตกลง", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700) }
                item("mine") {
                    EdityCard {
                        CardHead(if (mine.isEmpty()) "รอคุณอยู่" else "รอคุณอยู่ ${counts.waiting.whole}")
                        if (mine.isEmpty()) Text("ไม่มีออเดอร์ที่รอคุณ", Modifier.padding(top = 6.dp), color = Palette.Ink2)
                        OrderRows(mine)
                    }
                }
                val going = orders.filter { !it.employerNext.mine && !it.employerNext.done }
                val done = orders.filter { it.employerNext.done }
                if (going.isNotEmpty()) item("going") { EdityCard { CardHead("กำลังเดินงาน ${counts.moving.whole}"); OrderRows(going) } }
                if (done.isNotEmpty()) item("done") { EdityCard { CardHead("จบแล้ว ${counts.done.whole}"); OrderRows(done) } }
                moreRows(list)
            }
        }
    }
}

@Composable
private fun OrderRows(orders: List<Order>) = orders.forEachIndexed { i, o -> key(o.id) { if (i > 0) Hairline(); OrderRow(o) } }

/** one order: what it is, where it stands and whose move it is, what it costs */
@Composable
private fun OrderRow(o: Order) {
    val nav = LocalNav.current
    val next = o.employerNext
    Column(Modifier.fillMaxWidth().pressRow { nav.open(MarketRoute.OrderRoom(o.id)) }.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(o.title, style = Type.Base.medium)
                Facts("จ้าง ${o.creatorName}", "สั่งเมื่อ ${thDate(o.createdAt)}")
            }
            Column(horizontalAlignment = Alignment.End) {
                NumberText(baht(o.employerTotal), style = Type.Lg.semibold)
                Text("รวมค่าบริการ", style = Type.Xs, color = Palette.Ink2)
            }
        }
        Tag(Labels.orderStatus[o.status].orEmpty(), tone = if (o.status == OrderStatuss.COMPLETED) TagTone.Good else if (o.status == OrderStatuss.DISPUTED) TagTone.Bad else if (next.mine) TagTone.Sky else TagTone.Plain)
        Text(next.text, style = Type.Sm, color = if (next.mine) Palette.Ink else Palette.Ink2)
    }
}
