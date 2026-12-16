package com.edity.app.hub.deals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.dateTime
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.DealInvite
import com.edity.app.core.media.shareText
import com.edity.app.design.ButtonKind
import com.edity.app.design.Glyph
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.hub.planner.open
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.Facts
import com.edity.app.shared.copyText
import com.edity.app.shared.siteLink
import java.time.ZonedDateTime

val DealInvite.pageAddress get() = siteLink("/deal/$token")

/** a message the creator can paste into LINE as it is */
val DealInvite.message get() = "สรุปงาน \"$title\"\nราคา ${baht(price)} ส่งร่างแรกใน ${days.whole} วัน แก้ได้ ${revisions.whole} ครั้ง\nอ่านรายละเอียดและกดรับงานได้ที่ลิงก์นี้ เงินพักไว้กับ Edity จนงานเสร็จ\n$pageAddress"

/** a link for a client of the creator's own, and where it stands */
@Composable
internal fun DealLinkRow(d: DealInvite, onCancel: () -> Unit) {
    val nav = LocalNav.current
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val open = d.status == "open"
    val expired = d.status == "cancelled" && dateTime(d.expiresAt)?.isBefore(ZonedDateTime.now()) == true
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(d.title, style = Type.Base.medium, color = if (d.status == "cancelled") Palette.Ink2 else Palette.Ink)
                Facts(d.clientName, baht(d.price), if (open) "ใช้ได้ถึง ${thDate(d.expiresAt)}" else null)
                when {
                    d.status == "accepted" -> Tag("ลูกค้ากดรับแล้ว", tone = TagTone.Good)
                    open -> Tag("รอลูกค้ากดรับ", tone = TagTone.Sky)
                    else -> Tag(if (expired) "ลิงก์หมดอายุแล้ว" else "ยกเลิกแล้ว")
                }
            }
            if (open) Box {
                RoundIconButton("ตัวเลือกของลิงก์ ${d.title}", { menu = true }, glyph = Glyph.MoreVertical)
                Menu(menu, { menu = false }, listOf(
                    MenuItem("คัดลอกลิงก์", glyph = Glyph.Link) { context.copyText(d.pageAddress) },
                    MenuItem("คัดลอกพร้อมข้อความ", glyph = Glyph.Copy) { context.copyText(d.message, "คัดลอกแล้ว") },
                    MenuItem("ยกเลิกลิงก์", glyph = Glyph.Close, danger = true, onClick = onCancel),
                ))
            }
        }
        if (open) PillButton("ส่งให้ลูกค้า", { context.shareText(d.message, d.title) }, kind = ButtonKind.Line)
        if (d.status == "accepted" && !d.orderId.isNullOrEmpty()) PillButton("เปิดงาน", { nav.open(MarketRoute.OrderRoom(d.orderId)) }, kind = ButtonKind.Line)
    }
}
