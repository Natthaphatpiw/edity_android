package com.edity.app.market.job

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.whole
import com.edity.app.core.generated.JobPost
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.design.Avatar
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EmptyState
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.StepperRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.VerifiedName
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.market.FeeTable
import com.edity.app.market.fees
import com.edity.app.market.keptDraft
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Nav
import com.edity.app.shared.CallError
import com.edity.app.shared.Facts
import com.edity.app.shared.NumberField
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.math.round

private const val MinPrice = 100.0

@Serializable
internal data class OfferWords(val message: String = "", val price: Double = 0.0, val days: Int = 5) {
    /** a swap of goods may cost nothing; anything else starts at the server's own floor */
    fun wrong(job: JobPost) = if (price >= MinPrice || job.dealType == "barter" && price == 0.0) null else "ราคาอย่างน้อย ${baht(MinPrice)}"

    companion object {
        /** starts from what the brand wrote: the pay it set for everybody, or the low end of its budget */
        fun first(job: JobPost) = OfferWords(price = job.fixedPrice ?: if (job.budgetMin > 0) job.budgetMin else job.budgetMax)
    }
}

/** what is left for the creator, with the project file the brand pays extra for */
internal fun FeeTable.takeHome(job: JobPost, price: Double, pro: Boolean) =
    price - round(price * (if (pro) creatorProPct else creatorPct) / 100) + if (job.editableHandoff == true) editableHandoffCreatorThb else 0.0

/** A creator's offer for a post: for how much, how soon, and a word if they like. The AI can write a first draft they edit */
@Stable
internal class OfferDraft(private val jobId: String, start: OfferWords) {
    /** POST /v1/ai-tools/proposal-coach */
    @Serializable
    class Advice(val message: String = "", val sampleHook: String? = null, val suggestedPrice: Double? = null, val suggestedDays: Double? = null)

    var words by mutableStateOf(start)
    var advice by mutableStateOf<Advice?>(null)
        private set
    /** what was typed before the AI wrote over it */
    var before by mutableStateOf<String?>(null)
        private set
    var noProfile by mutableStateOf(false)
    /** the send button was pressed: what is wrong is said now */
    var asked by mutableStateOf(false)

    suspend fun coach() {
        val own = words.message.trim()
        // what is already typed tells the AI the angle the creator wants
        val a = Api.post<Advice>("/v1/ai-tools/proposal-coach", json("jobId" to jobId, "angle" to own.take(400)), timeout = 90_000)
        if (a.message.isBlank()) throw ApiException(502, "AI ยังร่างให้ไม่ได้ ลองอีกครั้ง")
        before = words.message.takeIf { own.isNotEmpty() }
        words = words.copy(message = a.message.take(2000))
        advice = a
        Session.refreshCredits()
    }

    fun undo() { before?.let { words = words.copy(message = it) }; before = null }

    suspend fun send() = try {
        Api.post<Unit>("/v1/market/jobs/$jobId/proposals", json("message" to words.message.trim(), "price" to words.price, "days" to words.days))
        true
    } catch (e: ApiException) {
        if (!e.needsProfile) throw e
        noProfile = true
        false
    }
}

/** The offers being written on one screen: closing the sheet, or opening it on another post, loses none of them */
@Stable
internal class OfferDesk(private val scope: CoroutineScope, kept: Map<String, OfferWords>) {
    private val drafts = mutableStateMapOf<String, OfferDraft>().apply { kept.forEach { (id, w) -> put(id, OfferDraft(id, w)) } }
    val words get() = drafts.mapValues { it.value.words }
    var job by mutableStateOf<JobPost?>(null)
        private set
    var open by mutableStateOf(false)

    fun answer(job: JobPost, nav: Nav) {
        if (Session.signedIn) return write(job)
        nav.withAccount("ยื่นข้อเสนอ") {
            // the guest may turn out to have answered it before, or to be the one who posted it
            scope.launch {
                val page = try { Api.get<JobPage>("/v1/market/jobs/${job.id}") } catch (_: ApiException) { return@launch write(job) }
                if (page.isOwner || page.mine != null) nav.open(MarketRoute.JobDetail(job.id)) else write(page.job)
            }
        }
    }

    private fun write(job: JobPost) {
        drafts.getOrPut(job.id) { OfferDraft(job.id, OfferWords.first(job)) }
        this.job = job
        open = true
    }

    fun draft(job: JobPost) = drafts[job.id]
    fun sent(job: JobPost) { open = false; drafts[job.id] = OfferDraft(job.id, OfferWords.first(job)) }
}

@Composable
internal fun offerDesk(): OfferDesk = keptDraft("answers", { emptyMap<String, OfferWords>() }, { scope, kept -> OfferDesk(scope, kept) }, { it.words })

/** Answering a post without leaving it. The creator's profile goes along, so a price and a day are enough */
@Composable
internal fun OfferSheet(desk: OfferDesk) {
    val job = desk.job ?: return
    key(job.id) { OfferSheet(desk, job) }
}

@Composable
private fun OfferSheet(desk: OfferDesk, job: JobPost) {
    val nav = LocalNav.current
    val draft = desk.draft(job) ?: return
    val send = action("send offer ${job.id}")
    val published = Session.creator?.status == "published" && !draft.noProfile
    BottomSheet(
        desk.open, { desk.open = false }, "ยื่นข้อเสนอ", help = job.title,
        bottom = {
            if (!published) PillButton("ไปที่โปรไฟล์ครีเอเตอร์", { desk.open = false; nav.open(HubRoute.HubProfile) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            else {
                send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
                PillButton(if (send.busy) "กำลังส่ง" else "ส่งข้อเสนอ", {
                    draft.asked = true
                    if (draft.words.wrong(job) == null) send.run {
                        if (draft.send()) {
                            desk.sent(job)
                            Toasts.show("ส่งข้อเสนอแล้ว รอแบรนด์ตัดสินใจ")
                            Changes.tell("jobs", "proposals")
                        }
                    }
                }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = send.busy)
            }
        },
    ) {
        if (!published) EmptyState("เปิดโปรไฟล์ครีเอเตอร์ก่อน แล้วค่อยยื่นข้อเสนอ", text = "นายจ้างจะเปิดดูช่องและผลงานของคุณก่อนตัดสินใจ", icon = DuoIcon.User)
        else Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Attached()
            OfferPrice(job, draft)
            OfferMessage(job, draft)
        }
    }
}

/** what the employer opens beside the price: the creator's own profile */
@Composable
private fun Attached() {
    val me = Session.creator ?: return
    val reach = me.platforms.sumOf { it.followers }
    Row(
        Modifier.fillMaxWidth().background(Palette.N100, Corner.field).padding(horizontal = 16.dp, vertical = 12.dp).semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(me.name, me.avatar, size = 44.dp)
        Column(Modifier.weight(1f)) {
            VerifiedName(me.name, me.verified)
            Facts(if (reach > 0) "ผู้ติดตาม ${count(reach)}" else null, if (me.completedOrders > 0) "ส่งงานแล้ว ${me.completedOrders.whole}" else null, "แนบโปรไฟล์ให้แล้ว")
        }
    }
}

@Composable
private fun OfferPrice(job: JobPost, draft: OfferDraft) {
    val f = fees()
    val w = draft.words
    if (job.fixedPrice != null) Labelled("ค่าจ้าง") { NumberText(baht(job.fixedPrice), style = Type.Xl.semibold) }
    else NumberField("ราคาที่เสนอ", w.price, { draft.words = w.copy(price = it) }, suffix = "บาท", ime = ImeAction.Done, check = { w.wrong(job) }, asked = draft.asked)
    StepperRow("ส่งร่างใน", w.days, { draft.words = draft.words.copy(days = it) }, 1..90, "วัน")
    if (w.price > 0) Column {
        val pro = Session.user?.plan == "pro"
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("คุณจะได้รับ", Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
            NumberText(baht(f.takeHome(job, w.price, pro)), Modifier.alignByBaseline(), style = Type.Lg.semibold)
        }
        Text(
            "หลังหักค่าบริการ ${pct(if (pro) f.creatorProPct else f.creatorPct)}" + if (job.editableHandoff == true) " รวมค่าไฟล์โปรเจกต์ ${baht(f.editableHandoffCreatorThb)}" else "",
            style = Type.Sm.tabular, color = Palette.Ink2,
        )
        if (job.fixedPrice != null) Text("แบรนด์จ่ายล่วงหน้าไว้แล้ว ค่าจ้างเท่ากันทุกคน ถ้าแบรนด์รับข้อเสนอ งานเริ่มทันที", Modifier.padding(top = 8.dp), style = Type.Sm, color = Palette.Ink2)
    }
}

@Composable
private fun OfferMessage(job: JobPost, draft: OfferDraft) {
    val coach = action("coach ${job.id}")
    val below = remember { BringIntoViewRequester() }
    // what came of it lands under the button, which may be the edge of the sheet
    LaunchedEffect(coach.error, draft.advice) { if (coach.error != null || draft.advice != null) below.bringIntoView() }
    Column(Modifier.bringIntoViewRequester(below)) {
        TextArea(
            draft.words.message, { draft.words = draft.words.copy(message = it) }, label = "ข้อความถึงแบรนด์ (ไม่บังคับ)",
            placeholder = "เคยรีวิวสินค้าคล้ายกัน ช่องของฉันคนดูส่วนใหญ่เป็นใคร จะถ่ายแบบไหน", help = "คนดูของคุณเป็นใคร และจะเปิดคลิปแบบไหน",
            minLines = 4, maxLines = 14, maxLength = 2000, enabled = !coach.busy,
        )
        PillButton(if (coach.busy) "กำลังเขียน" else "ให้ AI ร่างให้", { coach.run { draft.coach() } }, Modifier.padding(top = 14.dp), kind = ButtonKind.Line, busy = coach.busy)
        Text("AI อ่านประกาศกับโปรไฟล์ของคุณ ใช้เครดิตตามจริง แล้วคุณแก้ก่อนส่งได้", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
        CallError(coach.error, Modifier.padding(top = 10.dp))
        val a = draft.advice ?: return@Column
        val ai = a.suggestedPrice?.let { round(it) }?.takeIf { job.fixedPrice == null && it >= MinPrice && it != draft.words.price }
        if (!a.sampleHook.isNullOrBlank() || ai != null || draft.before != null) Column(Modifier.padding(top = 12.dp).fillMaxWidth().background(Palette.NoteSky, Corner.field).padding(14.dp)) {
            if (!a.sampleHook.isNullOrBlank()) {
                Text("ประโยคเปิดคลิปที่ลองใช้ได้", style = Type.Sm.medium)
                Text("“${a.sampleHook}”", style = Type.Sm)
            }
            if (ai != null) LinkButton("ใช้ราคาที่ AI แนะนำ ${baht(ai)}", { draft.words = draft.words.copy(price = ai) }, Modifier.offset(x = (-8).dp))
            draft.before?.let { LinkButton("เอาข้อความเดิมของฉันกลับมา", draft::undo, Modifier.offset(x = (-8).dp)) }
        }
    }
}
