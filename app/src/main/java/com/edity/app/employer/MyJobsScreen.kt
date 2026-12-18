package com.edity.app.employer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.Waiting
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PaymentCatalog
import com.edity.app.core.generated.PaymentCatalogAddon
import com.edity.app.core.generated.PaymentKinds
import com.edity.app.core.net.Api
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.SwipeAction
import com.edity.app.design.SwipeRow
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.hub.deals.message
import com.edity.app.hub.kit.featured
import com.edity.app.hub.planner.open
import com.edity.app.market.Folded
import com.edity.app.market.isOpen
import com.edity.app.market.isRush
import com.edity.app.market.pay
import com.edity.app.market.work.MyJobPosts
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.REMOVED
import com.edity.app.safety.removed
import com.edity.app.shared.Facts

/** the employer's own job posts: open ones first with their offers, closed ones folded away */
@Composable
fun MyJobsScreen() {
    val nav = LocalNav.current
    val list = resource("my posts", on = "jobs") { Api.get<MyJobPosts>("/v1/market/jobs/mine").posted }
    val sells = AppConfig.now.features.let { it.payments && it.digitalSales }
    // what showing a post first costs; null when nothing can be paid for
    val boost = if (sells) resource("boost price") { Api.get<PaymentCatalog>("/v1/payments/catalog") }.data?.takeIf { it.mode != "closed" }?.addons?.firstOrNull { it.kind == PaymentKinds.JOB_FEATURED } else null
    Page(
        "ประกาศงาน", onRefresh = { list.refresh() },
        actions = { RoundIconButton("ลงประกาศงาน", { nav.open(MarketRoute.JobNew()) }, glyph = Glyph.Plus, ink = true) },
    ) {
        loaded(list, { EdityCard { SkeletonRows(4) } }) { posted ->
            if (posted.isEmpty()) item("empty") {
                EdityCard {
                    EmptyState(
                        "ยังไม่มีประกาศงาน", text = "เล่างานครั้งเดียว บอกงบและวันส่งงาน ครีเอเตอร์ที่สนใจจะยื่นข้อเสนอพร้อมราคาเข้ามา คุณเลือกคนที่ชอบ แล้วจ่ายผ่าน Safe Pay ลงประกาศไม่มีค่าใช้จ่าย",
                        icon = DuoIcon.Megaphone, action = "ลงประกาศงาน", onAction = { nav.open(MarketRoute.JobNew()) },
                    )
                }
            } else {
                val (removed, standing) = posted.partition { it.removed }
                val (open, closed) = standing.partition { it.isOpen }
                item("head") { Text("ประกาศที่คุณลงไว้ และข้อเสนอที่ครีเอเตอร์ยื่นเข้ามา ราคาที่แต่ละคนเสนอมีแค่คุณที่เห็น", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700) }
                item("open") {
                    EdityCard {
                        CardHead("เปิดรับข้อเสนออยู่ ${open.size}")
                        if (open.isEmpty()) Text("ตอนนี้ไม่มีประกาศที่เปิดอยู่ ลงประกาศใหม่ได้จากปุ่มด้านบน", Modifier.padding(top = 6.dp), color = Palette.Ink2)
                        open.forEachIndexed { i, j -> key(j.id) { if (i > 0) Hairline(); OpenPost(j, boost) } }
                    }
                }
                if (removed.isNotEmpty()) item("removed") {
                    EdityCard {
                        CardHead("$REMOVED ${removed.size}", sub = "มีแค่คุณที่ยังเห็นประกาศเหล่านี้ จ้างจากประกาศไม่ได้ งานที่จ่ายเงินแล้วทำต่อได้ตามเดิม")
                        removed.forEachIndexed { i, j ->
                            key(j.id) {
                                if (i > 0) Hairline()
                                ListRow(j.title, sub = "ได้ ${j.proposalCount.toInt()} ข้อเสนอ ลงเมื่อ ${thDate(j.createdAt)}", onClick = { nav.open(MarketRoute.JobDetail(j.id)) })
                            }
                        }
                    }
                }
                if (closed.isNotEmpty()) item("closed") {
                    EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)) {
                        Folded("ประกาศที่ปิดรับแล้ว ${closed.size}") {
                            closed.forEachIndexed { i, j ->
                                key(j.id) {
                                    if (i > 0) Hairline()
                                    ListRow(j.title, sub = "ปิดรับแล้ว ได้ ${j.proposalCount.toInt()} ข้อเสนอ ลงเมื่อ ${thDate(j.createdAt)}", onClick = { nav.open(MarketRoute.JobDetail(j.id)) })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenPost(job: JobPost, boost: PaymentCatalogAddon?) {
    val nav = LocalNav.current
    val n = job.proposalCount.toInt()
    val promoted = job.featured == true
    val close = action("close ${job.id}")
    var closing by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SwipeRow(listOf(SwipeAction("ปิดรับ", Glyph.Close, label = "ปิดรับข้อเสนอ") { closing = true })) { offers -> Column(offers.fillMaxWidth().pressRow { nav.open(MarketRoute.JobDetail(job.id)) }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(job.title, style = Type.Base.medium)
            Facts(Labels.marketCategories[job.category], Labels.jobGoal[job.goal], "งบ ${job.pay}", if (job.due.isEmpty()) null else "ส่งงานภายใน ${thDate(job.due)}")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Tag(if (n > 0) "$n ข้อเสนอ" else "ยังไม่มีข้อเสนอ", tone = if (n > 0) TagTone.Sky else TagTone.Plain)
                if (promoted) Tag("โปรโมต")
                if (job.isRush) Tag("งานด่วน", tone = TagTone.Warn)
            }
        } }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton(if (n > 0) "ดูข้อเสนอ" else "ดูประกาศ", { nav.open(MarketRoute.JobDetail(job.id)) }, kind = ButtonKind.Line)
            PillButton("ปิดรับ", { closing = true }, kind = ButtonKind.Line)
            if (boost != null) PillButton("${if (promoted) "ต่ออีก ${boost.days.toInt()} วัน" else "ดันขึ้นบนสุด"} ${baht(boost.priceThb)}", { nav.open(MarketRoute.Checkout(PaymentKinds.JOB_FEATURED, job.id)) }, kind = ButtonKind.Line)
        }
        if (promoted && !job.featuredUntil.isNullOrEmpty()) Text("ประกาศนี้อยู่บนสุดถึง ${thDate(job.featuredUntil)} พร้อมป้ายโปรโมต", style = Type.Sm, color = Palette.Ink2)
        else if (boost != null) Text("แสดงก่อนประกาศอื่น ${boost.days.toInt()} วัน", style = Type.Sm, color = Palette.Ink2)
    }
    AskDialog(
        closing, { close.error = null; closing = false }, "ปิดรับข้อเสนอ", "ปิดรับข้อเสนอ",
        {
            close.run {
                Api.post<Unit>("/v1/market/jobs/${job.id}/close")
                closing = false
                Toasts.show("ปิดรับข้อเสนอแล้ว")
                Changes.tell("jobs")
                Waiting.refresh(now = true)
            }
        },
        text = if (n > 0) "ครีเอเตอร์จะยื่นเพิ่มไม่ได้ และเปิดกลับมาใหม่ไม่ได้ ข้อเสนอที่ได้มาแล้วยังเลือกรับได้เหมือนเดิม" else "หลังปิดแล้วเปิดกลับมาใหม่ไม่ได้ ถ้ายังอยากหาครีเอเตอร์ต้องลงประกาศใหม่",
        kind = ButtonKind.Danger, cancel = "ยังไม่ปิด", busy = close.busy,
    ) { close.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
}
