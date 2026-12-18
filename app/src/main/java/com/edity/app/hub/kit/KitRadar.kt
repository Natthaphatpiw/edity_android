package com.edity.app.hub.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.Waiting
import com.edity.app.core.format.baht
import com.edity.app.core.format.number
import com.edity.app.core.format.thDate
import com.edity.app.core.format.thDateNear
import com.edity.app.core.generated.BrandViewRadar
import com.edity.app.core.generated.MediaInquiry
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.Resource
import com.edity.app.core.state.action
import com.edity.app.core.state.firstOf
import com.edity.app.core.state.page
import com.edity.app.core.state.pagesAfter
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.ChipFlow
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Fill
import com.edity.app.design.Hairline
import com.edity.app.design.LinkButton
import com.edity.app.design.MoreRows
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Nav
import com.edity.app.shared.Facts
import com.edity.app.shared.copyText
import kotlinx.serialization.json.JsonElement

/** Who came to the page and who wrote. Totals for everyone; which clips and which shops are part of Pro */
internal fun LazyListScope.kitRadar(radar: Resource<BrandViewRadar>, nav: Nav) = loaded(radar, { EdityCard { SkeletonRows(4) } }) { r ->
    item("inquiries") {
        val list = pagesAfter("inquiries", first = remember(r.inquiries, r.inquiriesPage) { firstOf(r.inquiries, r.inquiriesPage) }, key = MediaInquiry::id) { page<MediaInquiry>(it, "/v1/mediakit/hub/inquiries") }
        EdityCard {
            if (list.items.isEmpty()) EmptyState("ยังไม่มีข้อความ", text = "แปะลิงก์ไว้ในโปรไฟล์ TikTok และ Instagram เมื่อแบรนด์กดขอใบเสนอราคา ข้อความจะขึ้นที่นี่และเป็นงานใหม่ในแพลนเนอร์", icon = DuoIcon.Chat) else {
                CardHead("ข้อความจากแบรนด์ ${list.total}")
                list.items.forEachIndexed { i, q -> key(q.id) { if (i > 0) Hairline(); InquiryRow(q, list, radar) } }
                MoreRows(list)
            }
        }
    }
    item("visits") {
        EdityCard {
            CardHead("คนที่เข้ามาดู 30 วันล่าสุด")
            Row(Modifier.padding(vertical = 10.dp).semantics(mergeDescendants = true) { }, verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) { Text("เปิดหน้า"); Text("7 วันล่าสุด ${number(r.views7d)}", style = Type.Sm, color = Palette.Ink2) }
                NumberText(number(r.views30d), style = Type.Xl3)
            }
            Hairline(Modifier.padding(bottom = 6.dp))
            PairRow("ดูเรตการ์ด", number(r.rateCardClicks30d))
            PairRow("เล่นคลิป", number(r.clipClicks30d))
            PairRow("ส่งข้อความ", number(r.inquiries30d))
            Text("หนึ่งคนนับวันละครั้งต่อหนึ่งอย่าง ไม่นับตอนคุณเปิดดูหน้าตัวเอง", Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.Ink2)
        }
    }
    if (r.isPro) {
        item("clips") {
            EdityCard {
                CardHead("คลิปที่ถูกกดดูมากที่สุด")
                val top = r.topTargets.orEmpty()
                if (top.isEmpty()) Text("ยังไม่มีคนกดดูคลิปใน 30 วันนี้", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
                top.forEachIndexed { i, t -> if (i > 0) Hairline(); PairRow(t.label, "${t.clicks.toInt()} ครั้ง") }
            }
        }
        item("log") { KitLog(r) }
    } else item("pro") {
        EdityCard {
            CardHead("ดูว่าร้านไหนเข้ามา และคลิปไหนดึงคนได้", sub = "แพ็กเกจ Pro เห็นชื่อร้านที่เข้าสู่ระบบไว้ คลิปที่ถูกกดมากที่สุด และหน้าของคุณจะไม่มีชื่อ Edity ด้านล่าง")
            PillButton("ดูแพ็กเกจ Pro", { nav.open(HubRoute.HubPlan) }, Modifier.padding(top = 14.dp))
        }
    }
}

private val Did = mapOf("view" to "เปิดหน้า", "ratecard" to "ดูเรตการ์ด", "clip" to "ดูคลิป", "inquiry" to "ส่งข้อความ")

@Composable
private fun KitLog(r: BrandViewRadar) = EdityCard {
    CardHead("ล่าสุด")
    val events = r.recentEvents.orEmpty()
    if (events.isEmpty()) Text("ยังไม่มีคนเข้ามาใน 30 วันนี้", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
    events.forEachIndexed { i, e ->
        if (i > 0) Hairline()
        val clip = if (e.action == "clip") r.topTargets?.firstOrNull { it.targetId == e.targetId }?.label else null
        Row(Modifier.padding(vertical = 10.dp).semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(e.company.ifEmpty { "ไม่ทราบชื่อ" }, style = Type.Base.medium)
                Facts(e.category.takeIf { e.company.isNotEmpty() }, listOfNotNull(Did[e.action] ?: e.action, clip).joinToString(" "))
            }
            Text(thDateNear(e.at), style = Type.Sm, color = Palette.Ink2)
        }
    }
    Text("ชื่อร้านขึ้นเฉพาะคนที่เข้าสู่ระบบด้วยบัญชีนายจ้างของ Edity", Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.Ink2)
}

/** a brand that wrote: what they want, where to answer, and how far it got */
@Composable
private fun InquiryRow(q: MediaInquiry, list: PagedList<MediaInquiry, Unit>, radar: Resource<BrandViewRadar>) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val act = action("inquiry ${q.id}")
    fun mark(status: String) {
        if (status == q.status) return
        fun put(s: String, before: String) {
            list.changeItems { all -> all.map { if (it.id == q.id) it.copy(status = s) else it } }
            val more = (if (s == "new") 1 else 0) - (if (before == "new") 1 else 0)
            radar.data = radar.data?.let { it.copy(inquiriesNew = (it.inquiriesNew + more).coerceAtLeast(0.0)) }
        }
        put(status, q.status)
        act.run {
            try { Api.patch<JsonElement>("/v1/mediakit/hub/inquiries/${q.id}", json("status" to status)) } catch (e: ApiException) { put(q.status, status); throw e }
            Waiting.refresh(now = true)
        }
    }
    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(q.brandName, style = Type.Lg.medium)
            Facts(thDate(q.createdAt), if (q.budget > 0) "งบ ${baht(q.budget)}" else null)
        }
        if (q.message.isNotEmpty()) Fill { Text(q.message) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ติดต่อกลับ", style = Type.Sm, color = Palette.Ink2)
                SelectionContainer { Text(q.contact, style = Type.Base.medium) }
            }
            PillButton("คัดลอก", { context.copyText(q.contact, "คัดลอกแล้ว") }, Modifier.semantics { contentDescription = "คัดลอกช่องทางติดต่อของ ${q.brandName}" }, kind = ButtonKind.Line)
        }
        ChipFlow(listOf("new" to "ใหม่", "replied" to "ตอบแล้ว", "converted" to "ได้งานแล้ว"), { it == q.status }, ::mark)
        act.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        if (!q.plannerItemId.isNullOrEmpty()) LinkButton("อยู่ในแพลนเนอร์แล้ว", { nav.open(HubRoute.PlannerItem(q.plannerItemId)) }, Modifier.offset(x = (-8).dp))
    }
}
