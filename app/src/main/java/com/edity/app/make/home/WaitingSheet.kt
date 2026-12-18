package com.edity.app.make.home

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.Waiting
import com.edity.app.core.session.Session
import com.edity.app.design.BottomSheet
import com.edity.app.design.DuoIcon
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Route

private class Wait(val count: Double, val to: Route, val icon: DuoIcon, val title: String, val text: String)

/** everything that waits for this person, from both sides of Edity */
@Composable
internal fun WaitingSheet(open: Boolean, onClose: () -> Unit) {
    val nav = LocalNav.current
    val c = Waiting.counts
    val rows = listOf(
        // the notice itself stands on top of both workspaces: this goes to the one they work in
        Wait(c.notices, if (c.employer > 0 && c.hub + c.invites + c.inquiries == 0.0 && Session.creator == null) EmployerRoute.EmployerHome else HubRoute.HubHome, DuoIcon.Shield, "ข่าวจากทีม Edity ${c.notices.toInt()} เรื่อง", "ทีมงานจัดการเนื้อหาที่คุณลงไว้"),
        Wait(c.hub, HubRoute.HubHome, DuoIcon.Briefcase, "งานที่รอคุณทำต่อ ${c.hub.toInt()} งาน", "ส่งร่าง แก้ตามที่ขอ หรือลงโพสต์"),
        Wait(c.employer, EmployerRoute.EmployerHome, DuoIcon.Receipt, "ออเดอร์และข้อเสนอที่รอคุณ ${c.employer.toInt()} รายการ", "จ่ายเงิน ตรวจร่าง ยืนยันโพสต์ หรือดูคนที่เสนองาน"),
        Wait(c.invites, HubRoute.Deals, DuoIcon.Megaphone, "มีคนชวนทำงาน ${c.invites.toInt()} งาน", "ตอบรับหรือปฏิเสธในดีลและคำเชิญ"),
        Wait(c.inquiries, HubRoute.HubMediaKit, DuoIcon.Chat, "ข้อความใหม่จากมีเดียคิท ${c.inquiries.toInt()} ข้อความ", "แบรนด์ติดต่อมาผ่านหน้ามีเดียคิทของคุณ"),
    ).filter { it.count > 0 }
    LaunchedEffect(open) { if (open) Waiting.refresh(now = true) }
    BottomSheet(open, onClose, title = "รอคุณอยู่", onRefresh = { Waiting.refresh(now = true) }) {
        if (rows.isEmpty()) Text("ตอนนี้ไม่มีอะไรรอ เมื่อมีงานส่งมา มีคนเสนองาน หรือถึงตาคุณในออเดอร์ จะขึ้นที่นี่", Modifier.padding(bottom = 12.dp), color = Palette.Ink2)
        rows.forEachIndexed { i, row ->
            if (i > 0) Hairline()
            ListRow(row.title, sub = row.text, icon = row.icon, onClick = { onClose(); nav.open(row.to) })
        }
    }
}
