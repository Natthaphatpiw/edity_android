package com.edity.app.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.CreatorService
import com.edity.app.core.generated.HubProfile
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.net.await
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.EmptyState
import com.edity.app.design.FormPage
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.Loaded
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.hub.planner.open
import com.edity.app.hub.services.PackFields
import com.edity.app.hub.services.ServiceDraft
import com.edity.app.market.FormCard
import com.edity.app.market.fees
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.removed
import com.edity.app.shared.CallError
import com.edity.app.shared.ChipPick
import com.edity.app.shared.ChipPicks
import com.edity.app.shared.OfferBox
import com.edity.app.shared.PictureField
import com.edity.app.shared.PriceCoach
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.jsonSaver
import com.edity.app.shared.showField
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
private data class ServiceStart(val service: CreatorService?, val profile: HubProfile)

/** one service: what it is, up to three packages, and the questions buyers always ask */
@Composable
fun ServiceEditScreen(route: HubRoute.ServiceEdit) {
    val nav = LocalNav.current
    val id = route.id
    val start = resource("service", id, on = "profile") {
        coroutineScope {
            val profile = async { Api.get<HubProfile>("/v1/hub/profile") }
            ServiceStart(if (id == null) null else Api.get<Paged<CreatorService>>("/v1/hub/services").items.firstOrNull { it.id == id }, profile.await())
        }
    }
    val s = start.data
    // what the Edity team took down cannot be edited either
    val missing = id != null && s != null && s.service?.removed != false
    var draft by rememberSaveable(stateSaver = jsonSaver<ServiceDraft?>()) { mutableStateOf(null) }
    var first by rememberSaveable(stateSaver = jsonSaver<ServiceDraft?>()) { mutableStateOf(null) }
    var tried by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(s) { if (s != null && !missing && draft == null) ServiceDraft.of(s.service, s.profile).let { draft = it; first = it } }
    val f = draft
    val leave = askBeforeLeaving(f != null && f != first)
    val save = action("save service")
    val live = !missing && s?.service?.status == "published"
    val open = s?.profile?.creator?.status == "published"
    val density = LocalDensity.current
    val top = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    fun send(publish: Boolean) {
        val now = draft ?: return
        tried = true
        if (now.problems.isNotEmpty()) { scope.launch { delay(60); top.showField(density) }; return }
        save.run {
            if (id == null) Api.post<JsonElement>("/v1/hub/services", now.body(publish)) else Api.put<JsonElement>("/v1/hub/services/$id", now.body(publish))
            Changes.tell("services")
            Toasts.show(if (publish) "เปิดขายแล้ว" else if (live) "บันทึกแล้ว" else "บันทึกฉบับร่างแล้ว")
            nav.back()
        }
    }

    FormPage(
        if (id == null) "ลงบริการใหม่" else "แก้ไขบริการ", onBack = leave,
        actions = if (!live || id == null) null else ({ RoundIconButton("ดูหน้าขาย", { nav.open(MarketRoute.ServiceDetail(id)) }, glyph = Glyph.Eye) }),
        bottom = if (f == null) null else ({
            CallError(save.error)
            if (live) PillButton(if (save.busy) "กำลังบันทึก" else "บันทึก", { send(false) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy) else {
                if (!open) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("เปิดขายได้เมื่อเปิดโปรไฟล์แล้ว", style = Type.Sm, color = Palette.Ink2)
                    LinkButton("เปิดโปรไฟล์", { nav.open(HubRoute.HubProfile) })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("บันทึกฉบับร่าง", { send(false) }, Modifier.weight(1f), kind = ButtonKind.Line, size = ButtonSize.Large, enabled = !save.busy)
                    PillButton(if (save.busy) "กำลังบันทึก" else "เปิดขาย", { send(true) }, Modifier.weight(1f), size = ButtonSize.Large, enabled = open, busy = save.busy)
                }
            }
        }),
    ) {
        Loaded(start, skeleton = { EdityCard { SkeletonRows(5) } }) {
            if (missing) return@Loaded EdityCard { EmptyState(s?.service?.title ?: "ไม่พบบริการนี้ในบัญชีของคุณ", text = s?.service?.let { Labels.removedNotes["service"] }, icon = DuoIcon.Store, action = "กลับไปรายการบริการ", onAction = { nav.back() }) }
            if (f == null) return@Loaded
            Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) {
                if (id == null) Text("หนึ่งบริการคือหนึ่งอย่างที่คุณรับทำ ถ้ารับหลายแบบ แยกเป็นหลายบริการจะหาเจอง่ายกว่า", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700)
                Box(Modifier.bringIntoViewRequester(top)) {
                    if (tried && f.problems.isNotEmpty()) Column(Modifier.fillMaxWidth().background(Palette.BadTint, Corner.field).padding(14.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("ยังกรอกไม่ครบ", style = Type.Sm.semibold, color = Palette.Bad)
                        f.problems.forEach { Text(it, style = Type.Sm, color = Palette.Bad) }
                    }
                }
                ServiceAbout(f, tried) { draft = it }
                ServicePackages(f, start.data?.profile, tried) { draft = it }
                ServiceQuestions(f) { draft = it }
            }
        }
    }
}

@Composable
private fun ServiceAbout(f: ServiceDraft, tried: Boolean, onChange: (ServiceDraft) -> Unit) = FormCard("บริการนี้คืออะไร") {
    EdityTextField(f.title, { onChange(f.copy(title = it)) }, label = "ชื่อบริการ", help = "บอกสิ่งที่ลูกค้าได้ เช่น รีวิวสกินแคร์ลง TikTok 1 คลิป พร้อมปักตะกร้า", error = if (tried && !f.titleOk) "อย่างน้อย 8 ตัวอักษร" else null, maxLength = 100)
    Labelled("หมวด") { ChipPick(Labels.marketCategories, f.category, { onChange(f.copy(category = it)) }) }
    Labelled("ลงงานที่ช่องไหน", error = if (tried && f.platforms.isEmpty()) "เลือกอย่างน้อยหนึ่งที่" else null) { ChipPicks(Labels.platforms, f.platforms, { onChange(f.copy(platforms = it)) }, most = 4) }
    TextArea(
        f.description, { onChange(f.copy(description = it)) }, label = "รายละเอียด", help = "ทำอะไรให้บ้าง ขั้นตอนเป็นอย่างไร ต้องการอะไรจากลูกค้า (สินค้า บรีฟ ข้อห้าม)",
        error = if (tried && !f.textOk) "อย่างน้อย 30 ตัวอักษร" else null, minLines = 5, maxLines = 16, maxLength = 3000,
    )
    Labelled("รูปปก", help = "ไม่บังคับ ภาพจากคลิปที่เคยทำ ช่วยให้นายจ้างเห็นงานก่อนกดเข้ามา") { PictureField("ใส่รูปปก", f.cover, { onChange(f.copy(cover = it)) }, "cover") }
}

@Composable
private fun ServicePackages(f: ServiceDraft, profile: HubProfile?, tried: Boolean, onChange: (ServiceDraft) -> Unit) {
    val fees = fees()
    val fee = if (Session.user?.plan == "pro") fees.creatorProPct else fees.creatorPct
    // the packages before Edity's suggestion took their place
    var before by rememberSaveable(stateSaver = jsonSaver<List<ServiceDraft.Pack>?>()) { mutableStateOf(null) }
    val coach = action("three packs")
    FormCard("แพ็กเกจและราคา", sub = "ใส่ได้ 1 ถึง 3 แบบ ราคาที่ตั้งคือราคาที่นายจ้างเห็น คุณได้รับหลังหักค่าบริการ ${pct(fee)} เมื่องานจบ") {
        val old = before
        OfferBox(
            if (old == null) "ยังไม่แน่ใจเรื่องราคา ให้ Edity เสนอ 3 แพ็กเกจจากผู้ติดตามและยอดดูในโปรไฟล์ของคุณ" else "ใส่ให้แล้ว 3 แพ็กเกจ แก้ราคาและรายละเอียดได้ทุกช่อง",
            if (old == null) "ช่วยตั้ง 3 แพ็กเกจ" else "กลับไปแบบเดิม",
            {
                if (old != null) { onChange(f.copy(packages = old)); before = null } else coach.run {
                    val packs = f.threePacks(profile ?: return@run)
                    before = f.packages
                    onChange(f.copy(packages = packs))
                }
            },
            busy = "กำลังคิดราคา".takeIf { coach.busy }, error = coach.error,
        ) { Text(PriceCoach.Note, style = Type.Sm, color = Palette.N700) }
        f.packages.forEachIndexed { i, p ->
            key(p.key) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (i > 0) Hairline()
                    Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Heading("แพ็กเกจ ${i + 1}", Modifier.weight(1f), style = Type.Lg.semibold)
                        if (f.packages.size > 1) RoundIconButton("เอาแพ็กเกจ ${i + 1} ออก", { onChange(f.copy(packages = f.packages - p)) }, glyph = Glyph.Trash)
                    }
                    PackFields(p, { n -> onChange(f.copy(packages = f.packages.map { if (it.key == p.key) n else it })) }, tried, fee, fees.buyerPct)
                }
            }
        }
        if (f.packages.size < 3) PillButton("เพิ่มแพ็กเกจ", { onChange(f.copy(packages = f.packages + ServiceDraft.empty(f.packages.size))) }, kind = ButtonKind.Line, glyph = Glyph.Plus)
    }
}

@Composable
private fun ServiceQuestions(f: ServiceDraft, onChange: (ServiceDraft) -> Unit) = FormCard("คำถามที่ลูกค้าถามบ่อย", sub = "ไม่บังคับ ตอบไว้ก่อนช่วยลดการถามซ้ำ เช่น ต้องส่งสินค้าไปที่ไหน รับสินค้ากลุ่มไหนบ้าง") {
    f.faq.forEachIndexed { i, q ->
        fun put(n: ServiceDraft.Question) = onChange(f.copy(faq = f.faq.map { if (it.key == q.key) n else it }))
        key(q.key) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ข้อที่ ${i + 1}", Modifier.weight(1f), style = Type.Base.medium)
                    RoundIconButton("ลบข้อที่ ${i + 1}", { onChange(f.copy(faq = f.faq - q)) }, glyph = Glyph.Trash)
                }
                EdityTextField(q.q, { put(q.copy(q = it)) }, label = "คำถาม", maxLength = 120, ime = ImeAction.Next)
                TextArea(q.a, { put(q.copy(a = it)) }, label = "คำตอบ", minLines = 2, maxLines = 6, maxLength = 400)
            }
        }
    }
    if (f.faq.size < 6) PillButton("เพิ่มคำถาม", { onChange(f.copy(faq = f.faq + ServiceDraft.Question())) }, kind = ButtonKind.Line, glyph = Glyph.Plus)
}
