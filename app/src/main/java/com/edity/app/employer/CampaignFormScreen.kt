package com.edity.app.employer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.generated.Campaign
import com.edity.app.core.generated.EmployerPlanIds
import com.edity.app.core.generated.UgcPackDef
import com.edity.app.core.generated.UgcPackOrder
import com.edity.app.core.net.Api
import com.edity.app.core.net.await
import com.edity.app.core.state.Ask
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.BackHandler
import com.edity.app.design.ButtonSize
import com.edity.app.design.Chip
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.FormPage
import com.edity.app.design.LocalSide
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.bleed
import com.edity.app.design.loaded
import com.edity.app.employer.campaign.CampaignBriefStep
import com.edity.app.employer.campaign.CampaignCost
import com.edity.app.employer.campaign.CampaignDetail
import com.edity.app.employer.campaign.CampaignDraft
import com.edity.app.employer.campaign.CampaignMoneyStep
import com.edity.app.employer.campaign.CampaignNews
import com.edity.app.employer.campaign.CampaignProductStep
import com.edity.app.employer.campaign.CampaignSays
import com.edity.app.employer.campaign.CampaignSummary
import com.edity.app.employer.campaign.Part
import com.edity.app.employer.campaign.name
import com.edity.app.hub.me.step
import com.edity.app.hub.planner.entries
import com.edity.app.market.fees
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.jsonSaver
import com.edity.app.shared.showField
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import kotlin.math.max

/** what the form has to know before it can open */
private class FormStart(val plan: EmployerPlanState, val campaign: Campaign? = null, val pack: UgcPackDef? = null, val order: UgcPackOrder? = null, val category: String? = null)

private suspend fun loadForm(pack: String?, id: String?): FormStart = coroutineScope {
    val plan = async { Api.get<EmployerPlanState>("/v1/employer/plan") }
    if (id != null) {
        val d = Api.get<CampaignDetail>("/v1/employer/campaigns/$id")
        val p = d.pack
        val sold = if (p == null) null else packsPage(Ask(limit = 1)).extra.firstOrNull { it.id == p.packId }
        FormStart(plan.await(), d.campaign, sold, p?.let { UgcPackOrder(id = it.id, packId = it.packId, clipsTotal = it.clipsTotal, clipsUsed = it.clipsUsed, campaignId = id) })
    } else {
        val mine = Api.get<MyEmployer>("/v1/employer/profile").employer
        var shelf = if (pack == null) null else packsPage(Ask(limit = 50))
        // a pack opened from an old link can be further down
        while (shelf != null && shelf.items.none { it.id == pack }) shelf = shelf.then(packsPage(Ask(shelf.next ?: break, 50)), UgcPackOrder::id)
        val order = shelf?.items?.firstOrNull { it.id == pack }
        FormStart(plan.await(), pack = shelf?.extra?.firstOrNull { it.id == order?.packId }, order = order, category = mine?.categories?.firstOrNull())
    }
}

/** a new campaign, one that runs on a paid clip pack, or the terms of an existing one */
@Composable
fun CampaignFormScreen(pack: String? = null, id: String? = null) {
    val nav = LocalNav.current
    val title = if (id == null) "สร้างแคมเปญ" else "แก้แคมเปญ"
    val start = resource("form start") { loadForm(pack, id) }
    val s = start.data
    when {
        s == null -> Page(title, onRefresh = { start.refresh() }) { loaded(start, { EdityCard { SkeletonRows(5) } }) { } }
        pack != null && (s.pack == null || !s.order?.campaignId.isNullOrEmpty()) -> Page("สร้างแคมเปญจากแพ็ก") {
            val used = s.order?.campaignId?.ifEmpty { null }
            item("gone") {
                EdityCard {
                    EmptyState(
                        if (used != null) "แพ็กนี้เปิดแคมเปญไปแล้ว" else "ไม่พบแพ็กคลิปนี้ในบัญชีของคุณ", icon = DuoIcon.Layers,
                        action = if (used != null) "ไปที่แคมเปญ" else "ดูแพ็กคลิป", onAction = { nav.replace(if (used != null) EmployerRoute.Campaign(used) else EmployerRoute.Packs) },
                    )
                }
            }
        }
        else -> CampaignForm(s, title)
    }
}

@Serializable
private data class CampaignAnswer(val campaign: Campaign = Campaign(), val askedAgain: Double = 0.0)

private val Steps = listOf("สินค้าและรูปแบบงาน", "บรีฟ", "ค่าจ้างและเวลา")

/** Three short steps: what it is, the brief, then money and dates. The cost of one creator stays in view at the foot */
@Composable
private fun CampaignForm(s: FormStart, title: String) {
    val nav = LocalNav.current
    val editing = s.campaign != null
    val packed = s.pack != null
    val first = remember { s.campaign?.let { CampaignDraft.of(it) } ?: CampaignDraft.new(s.category, s.pack, s.order?.clipsTotal) }
    var d by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(first) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    // the steps whose button was pressed show what is wrong in them, from then on as it is typed
    var checked by rememberSaveable { mutableStateOf(listOf<Int>()) }
    var warnings by rememberSaveable { mutableStateOf(listOf<String>()) }
    val planNow = employerPlan().data ?: s.plan
    val plan = planNow.now
    val most = max(plan.maxCreatorsPerCampaign, s.campaign?.creatorsWanted ?: 0.0)
    val says = CampaignSays(d.problems(most, packed), step in checked)
    val density = LocalDensity.current
    val spots = remember { Part.entries.associateWith { BringIntoViewRequester() } }
    var goTo by remember { mutableStateOf<Part?>(null) }
    val save = action("save campaign")
    val leave = askBeforeLeaving(d != first && (editing || step == 0) && !save.busy, if (editing) "ที่แก้ไว้ยังไม่ได้บันทึก" else "แคมเปญนี้ยังไม่ได้สร้าง", "ออกโดยไม่บันทึก", "ทำต่อ")
    BackHandler(!editing && step > 0) { step-- }
    fees()
    LaunchedEffect(goTo) { goTo?.let { withFrameNanos { }; spots.getValue(it).showField(density); goTo = null } }

    fun send() {
        val last = editing || step == 2
        checked = (checked + if (last) listOf(0, 1, 2) else listOf(step)).distinct()
        val bad = d.problems(most, packed).keys.filter { last || it.step == step }.minByOrNull { it.step }
        if (bad != null) { step = bad.step; goTo = bad; return }
        if (!last) { step++; return }
        save.run {
            val c = s.campaign
            if (c != null) {
                val n = Api.patch<CampaignAnswer>("/v1/employer/campaigns/${c.id}", d.body()).askedAgain.toInt()
                if (n > 0) CampaignNews.said[c.id] = "บันทึกแล้ว เงื่อนไขเปลี่ยนไป เราถามครีเอเตอร์ $n คนที่ตอบรับไว้อีกครั้ง จ้างได้เมื่อเขาตอบ" else Toasts.show("บันทึกแล้ว")
                Changes.tell("campaigns")
                nav.back()
            } else {
                val made = Api.post<CampaignAnswer>("/v1/employer/campaigns", d.body("publish" to d.publish, "packOrderId" to s.order?.id)).campaign
                Changes.tell("campaigns", "jobs", "packs")
                nav.replace(EmployerRoute.Campaign(made.id))
            }
        }
    }
    key(step) {
        FormPage(
            title, onBack = { if (!editing && step > 0) step-- else leave() },
            bottom = {
                CallError(save.error?.takeIf { !it.needsPlan })
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!packed && !editing && d.budget > 0) Column(Modifier.semantics(mergeDescendants = true) { }) {
                        Text("คุณจ่ายต่อคน", style = Type.Xs, color = Palette.N700)
                        NumberText(baht(CampaignCost(d.budget, d.editableHandoff, plan.buyerFeePct).total), style = Type.Xl)
                    }
                    PillButton(if (save.busy) "กำลังบันทึก" else if (editing) "บันทึกการแก้ไข" else if (step < 2) "ต่อไป" else "สร้างแคมเปญ", ::send, Modifier.weight(1f), size = ButtonSize.Large, busy = save.busy)
                }
            },
        ) {
            StepChips(step, free = editing) { step = it }
            when (step) {
                0 -> {
                    Text(
                        if (editing) "งานที่จ้างไปแล้วยังใช้เงื่อนไขเดิม ถ้าแก้ค่าจ้าง กำหนดส่ง หรือข้อตกลง คนที่ตอบรับไว้แต่ยังไม่ได้จ้างจะถูกถามใหม่"
                        else if (s.pack != null) "ใช้${s.pack.name}ที่ซื้อไว้ ค่าจ้างและสิทธิ์ยิงแอดเป็นไปตามแพ็ก เหลือแค่เขียนบรีฟ"
                        else "บรีฟเดียว จ้างครีเอเตอร์ได้หลายคน แล้วตามงานทุกคนในหน้าเดียว",
                        Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700,
                    )
                    CampaignProductStep(d, { d = it }, says, spots, packed, agency = planNow.plan == EmployerPlanIds.AGENCY)
                }
                1 -> CampaignBriefStep(d, { d = it }, says, spots, warnings, { warnings = it }, fixedPrice = packed)
                else -> {
                    CampaignMoneyStep(d, { d = it }, says, spots, plan, most.toInt(), packed, isNew = !editing)
                    CampaignSummary(d, plan, s.pack, s.order?.clipsTotal)
                }
            }
        }
    }
    PlanLimit(save.error) { save.error = null }
}

/** where the form is; going back is always open, going ahead goes through the button at the foot */
@Composable
private fun StepChips(step: Int, free: Boolean, go: (Int) -> Unit) {
    val at = rememberLazyListState(step)
    LazyRow(
        Modifier.bleed(), at, contentPadding = PaddingValues(start = LocalSide.current, end = LocalSide.current, top = 4.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(Steps.size) { i -> Chip("${i + 1} ${Steps[i]}", i == step, { go(i) }, Modifier.semantics { contentDescription = "ขั้นที่ ${i + 1} ${Steps[i]}" }, enabled = free || i <= step) }
    }
}
