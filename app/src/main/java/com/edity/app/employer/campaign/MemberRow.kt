package com.edity.app.employer.campaign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.Campaign
import com.edity.app.core.generated.CampaignMember
import com.edity.app.core.generated.CampaignMemberOrder
import com.edity.app.core.generated.CampaignMemberStatuss
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.OrderStatuss
import com.edity.app.core.media.openLink
import com.edity.app.core.net.Api
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.design.AskDialog
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.Fill
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.tabular
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.market.PersonName
import com.edity.app.market.safeLink
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.copyText

/** one creator of a campaign: where they stand, the parcel, the draft and the post, and the next thing to press */
@Composable
internal fun MemberRow(d: CampaignDetail, m: CampaignMember, feePct: Double) {
    val nav = LocalNav.current
    val c = d.campaign
    val o = m.order
    val ships = o != null && (o.status == OrderStatuss.IN_PROGRESS || o.status == OrderStatuss.REVISION_REQUESTED)
    val myMove = o != null && o.stuck != true && o.status in listOf(OrderStatuss.AWAITING_PAYMENT, OrderStatuss.DRAFT_SUBMITTED, OrderStatuss.POSTED)
    val hires = m.status == CampaignMemberStatuss.APPLIED && !c.ended && c.jobRemoved != true
    var hiring by rememberSaveable { mutableStateOf(false) }
    var shipping by rememberSaveable { mutableStateOf(false) }
    var removing by rememberSaveable { mutableStateOf(false) }
    val remove = action("remove ${m.id}")
    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MemberPerson(m, c)
        Tag(
            (if (o != null && m.status != CampaignMemberStatuss.SHIPPED) Labels.orderStatus[o.status] else Labels.campaignMemberStatus[m.status]).orEmpty(),
            // sky waits for the employer, green is done, red has a problem
            tone = when { o == null -> if (m.status == CampaignMemberStatuss.APPLIED && c.jobRemoved != true) TagTone.Sky else TagTone.Plain; o.status == OrderStatuss.COMPLETED -> TagTone.Good; o.status == OrderStatuss.DISPUTED -> TagTone.Bad; myMove -> TagTone.Sky; else -> TagTone.Plain },
        )
        if (ships && !o?.dueAt.isNullOrEmpty()) Text("ส่งร่างภายใน ${thDate(o?.dueAt)}", style = Type.Sm, color = Palette.Ink2)
        if (o == null && m.message.isNotEmpty()) Text("“${m.message}”", style = Type.Sm, color = Palette.Ink2, maxLines = 4)
        if (o != null) {
            if (o.trackingNo.isNotEmpty()) CodeLine(o.carrier.ifEmpty { "เลขพัสดุ" }, o.trackingNo, "คัดลอกเลขพัสดุแล้ว", onEdit = if (ships) ({ shipping = true }) else null)
            else if (c.sendsProduct && o.status == OrderStatuss.AWAITING_PAYMENT) Text("สินค้าส่งได้หลังชำระเงิน", style = Type.Sm, color = Palette.Ink2)
            MemberClip(o)
            if (o.sparkCode.isNotEmpty()) CodeLine("โค้ด Spark Ads", o.sparkCode, "คัดลอกโค้ดแล้ว")
            val label = if (o.stuck == true) "ไปต่อไม่ได้ ดูออเดอร์" else when (o.status) { OrderStatuss.AWAITING_PAYMENT -> if (m.isDemo) "ซ้อมจ่าย" else "ชำระคนนี้"; OrderStatuss.DRAFT_SUBMITTED -> "ตรวจร่าง"; OrderStatuss.POSTED -> "ยืนยันโพสต์"; else -> "เปิดห้องงาน" }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (ships && c.sendsProduct && o.trackingNo.isEmpty()) PillButton("ใส่เลขพัสดุ", { shipping = true }, kind = ButtonKind.Line)
                PillButton(label, { nav.open(MarketRoute.OrderRoom(o.id)) }, kind = ButtonKind.Line)
            }
        } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (hires) PillButton("จ้างคนนี้", { hiring = true })
            LinkButton("เอาออก", { removing = true }, (if (hires) Modifier else Modifier.offset(x = (-8).dp)).semantics { contentDescription = "เอา ${m.name} ออก" })
        }
    }
    HireSheet(hiring, { hiring = false }, d, m, feePct)
    if (o != null) ParcelSheet(shipping, { shipping = false }, o, m.name)
    AskDialog(
        removing, { remove.error = null; removing = false }, "เอา ${m.name} ออกจากแคมเปญ", "เอาออก",
        { remove.run { Api.delete<Unit>("/v1/employer/campaigns/${c.id}/members/${m.id}"); removing = false; Toasts.show("เอา ${m.name} ออกแล้ว"); Changes.tell("campaigns") } },
        text = if (m.status == CampaignMemberStatuss.INVITED) "คำชวนจะถูกยกเลิก ชวนใหม่ภายหลังได้" else "จะหายจากรายชื่อนี้ ชวนใหม่ภายหลังได้", kind = ButtonKind.Danger, cancel = "เก็บไว้", busy = remove.busy,
    ) { remove.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
}

@Composable
private fun MemberPerson(m: CampaignMember, c: Campaign) {
    val nav = LocalNav.current
    val who = m.creator
    val price = m.order?.price ?: m.price ?: c.budgetPerCreator
    val theirs = m.order == null && m.price != null && m.price != c.budgetPerCreator
    Row((if (who == null) Modifier else Modifier.pressRow(label = "เปิดโปรไฟล์") { nav.open(MarketRoute.CreatorDetail(who.handle)) }).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(who?.name ?: "?", who?.avatar)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (who != null) PersonName(who.name, who.verified, who.demo) else Text("ครีเอเตอร์ที่ปิดบัญชีแล้ว", style = Type.Base.medium)
            Text((if (price > 0) baht(price) else "แลกสินค้า") + if (theirs) " ที่ครีเอเตอร์เสนอ" else "", style = Type.Sm.tabular, color = Palette.Ink2)
        }
        if (who != null) Icon(Glyph.Next, size = 16.dp, tint = Palette.N400)
    }
}

@Composable
private fun MemberClip(o: CampaignMemberOrder) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val post = safeLink(o.postUrl)
    val draft = o.reviewToken?.ifEmpty { null }
    if (draft == null && post == null) return
    Row(Modifier.offset(x = (-8).dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (draft != null) LinkButton("เปิดร่างคลิป", { nav.open(MarketRoute.ReviewRoom(draft)) })
        if (post != null) LinkButton("ดูโพสต์จริง", { context.openLink(post) })
    }
}

/** a code or a number that is copied with one press */
@Composable
private fun CodeLine(title: String, code: String, said: String, onEdit: (() -> Unit)? = null) {
    val context = LocalContext.current
    Fill(padding = PaddingValues(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = Type.Xs, color = Palette.Ink2)
                SelectionContainer { Text(code, style = Type.Row.medium.tabular) }
            }
            if (onEdit != null) LinkButton("แก้", onEdit, Modifier.semantics { contentDescription = "แก้เลขพัสดุ" })
            RoundIconButton("คัดลอก$title", { context.copyText(code, said) }, glyph = Glyph.Copy)
        }
    }
}
