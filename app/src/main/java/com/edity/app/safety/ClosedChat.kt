package com.edity.app.safety

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.state.action
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.market.order.OrderView
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav

/** The place of the conversation once one side blocked the other. Only the one who did is told so */
@Composable
internal fun ClosedChat(d: OrderView) {
    val nav = LocalNav.current
    val open = action("open chat")
    val mine = d.order.blockId
    EdityCard {
        CardHead(
            if (mine != null) "คุณบล็อก ${d.other} ไว้" else "แชตนี้ปิดแล้ว",
            sub = (if (mine != null) "ทั้งสองฝ่ายส่งข้อความหากันไม่ได้" else "ส่งข้อความในออเดอร์นี้ไม่ได้") + " งานที่จ่ายเงินแล้วยังส่ง ตรวจ และแจ้งปัญหาได้ตามเดิม",
        )
        open.error?.let { Notice(it.message, Modifier.padding(top = 10.dp), NoticeTone.Bad) }
        if (mine != null) FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("เลิกบล็อก", { open.run { SafetyDesk.unblock(mine, d.other) } }, kind = ButtonKind.Line, busy = open.busy)
            PillButton("ดูคนที่บล็อกไว้", { nav.open(AccountRoute.Blocked) }, kind = ButtonKind.Line)
        }
    }
}
