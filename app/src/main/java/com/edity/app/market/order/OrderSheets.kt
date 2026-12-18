package com.edity.app.market.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.design.AskDialog
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.press
import com.edity.app.safety.tip

/** Everything that opens over the order room. A step that cannot be taken back says what it does before it does it */
@Composable
internal fun OrderSheets(desk: OrderDesk, d: OrderView) {
    Ask(desk, OrderSheet.Approve, "อนุมัติร่างนี้", if (d.order.needsPost == false) "อนุมัติแล้วงานจบทันที เงินจะถูกปล่อยให้ครีเอเตอร์ และขอแก้เพิ่มไม่ได้" else "อนุมัติแล้วขอแก้เพิ่มไม่ได้ ครีเอเตอร์จะลงโพสต์จริงแล้วส่งลิงก์มาให้ยืนยัน", Labels.actionLabel["approve_draft"].orEmpty(), "approve_draft")
    Ask(desk, OrderSheet.Release, "ยืนยันโพสต์และปล่อยเงิน", "ปล่อยเงินแล้วเรียกคืนไม่ได้ ถ้าโพสต์ยังไม่ตรงกับร่างที่อนุมัติ ${d.order.tip("คุยในแชตหรือ")}แจ้งปัญหาก่อน", "ปล่อยเงิน", "confirm_post")
    Ask(desk, OrderSheet.Cancel, "ยกเลิกออเดอร์นี้", "ยังไม่มีการชำระเงิน ยกเลิกแล้วเปิดกลับมาไม่ได้ ถ้าเปลี่ยนใจต้องสร้างออเดอร์ใหม่", Labels.actionLabel["cancel"].orEmpty(), "cancel", ButtonKind.Delete)
    ReviseSheet(desk, d)
    TrackingSheet(desk, d.order)
    RateSheet(desk, d.order.creatorName)
    DisputeSheet(desk, d)
    PostSheet(desk, d.order)
    SparkSheet(desk, d.order)
    DraftSheet(desk, d)
    ClipSheet(desk, d.order)
    HandoffSheet(desk, d.order.id)
}

@Composable
private fun Ask(desk: OrderDesk, which: OrderSheet, title: String, text: String, yes: String, action: String, kind: ButtonKind = ButtonKind.Ink) =
    AskDialog(
        desk.sheet == which, desk::close, title, yes, { desk.press.run { desk.act(action) } }, text, kind, cancel = "ยังก่อน", busy = desk.press.busy,
        content = desk.press.error?.let { e -> { Notice(e.message, tone = NoticeTone.Bad) } },
    )

/** a sheet of the order room with its one button; what went wrong stands right above it */
@Composable
internal fun StepSheet(
    desk: OrderDesk, which: OrderSheet, title: String, help: String?, button: String, ready: Boolean, onSend: suspend () -> Unit,
    kind: ButtonKind = ButtonKind.Ink, content: @Composable ColumnScope.() -> Unit,
) = BottomSheet(
    desk.sheet == which, desk::close, title, help,
    bottom = {
        desk.press.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        PillButton(button, { desk.press.run { onSend() } }, Modifier.fillMaxWidth(), kind = kind, size = ButtonSize.Large, enabled = ready, busy = desk.press.busy)
    },
) { Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp), content = content) }
