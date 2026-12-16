package com.edity.app.hub.money

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.generated.CreatorTaxInfo
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.media.shareText
import com.edity.app.core.store.Store
import com.edity.app.core.upload.text
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Segmented
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.kept
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.hub.planner.open
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.copyText

private var politeEnd by Store.text("finance.polite", "ค่ะ")

/** work that is up but not paid, 15 and 30 days on, with a message ready to send */
@Composable
internal fun LateMoney(items: List<PlannerItem>, tax: CreatorTaxInfo) {
    val nav = LocalNav.current
    var asking by rememberSaveable { mutableStateOf<String?>(null) }
    EdityCard {
        CardHead("ลงคลิปแล้วเกิน 15 วัน ยังไม่ได้เงิน", sub = "${items.size} งาน รวม ${baht(items.sumOf { it.amount })} นับทุกปี")
        items.forEachIndexed { i, it ->
            key(it.id) {
                if (i > 0) Hairline()
                Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(it.title, style = Type.Base.medium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (it.brand.isNotEmpty()) Text(it.brand, style = Type.Sm, color = Palette.Ink2)
                                Tag("${it.daysUnpaid} วันแล้ว", tone = TagTone.Bad)
                            }
                        }
                        NumberText(baht(it.amount), style = Type.Lg.semibold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton("ข้อความตามเงิน", { asking = it.id })
                        PillButton("ได้เงินแล้ว", { nav.open(HubRoute.JobMoney(it.id, paid = true)) }, kind = ButtonKind.Line)
                    }
                }
            }
        }
    }
    kept(items.firstOrNull { it.id == asking })?.let { MoneyReminder(asking != null, it, tax) { asking = null } }
}

/** the message, with the ending the creator speaks with; theirs to change before it goes out */
@Composable
private fun MoneyReminder(open: Boolean, item: PlannerItem, tax: CreatorTaxInfo, onClose: () -> Unit) {
    val context = LocalContext.current
    var end by rememberSaveable { mutableStateOf(politeEnd) }
    var text by rememberSaveable(item.id) { mutableStateOf(Books.reminder(item, end, tax)) }
    BottomSheet(
        open, onClose, "ข้อความตามเงิน", help = item.clientContact?.ifEmpty { null }?.let { "ส่งให้ลูกค้าทาง $it" } ?: "แก้ให้เป็นคำของคุณเองก่อนส่งได้",
        bottom = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("คัดลอก", { context.copyText(text, "คัดลอกแล้ว") }, Modifier.weight(1f), kind = ButtonKind.Line, size = ButtonSize.Large)
                PillButton("ส่งข้อความ", { context.shareText(text) }, Modifier.weight(1f), size = ButtonSize.Large)
            }
        },
    ) {
        Segmented(listOf("ค่ะ" to "ลงท้าย ค่ะ", "ครับ" to "ลงท้าย ครับ"), end, { end = it; politeEnd = it; text = Books.reminder(item, it, tax) })
        TextArea(text, { text = it }, Modifier.padding(top = 14.dp), label = "ข้อความ", minLines = 5, maxLines = 12)
    }
}
