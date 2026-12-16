package com.edity.app.market.job

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.JobPost
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Fill
import com.edity.app.design.FormPage
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.Loaded
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.market.fees
import com.edity.app.market.keptDraft
import com.edity.app.market.order.draft
import com.edity.app.market.order.post
import com.edity.app.market.pay
import com.edity.app.market.pct
import com.edity.app.market.work.CardSkeletons
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.Facts
import com.edity.app.shared.NumberField
import com.edity.app.shared.askBeforeLeaving
import kotlin.math.round
import kotlinx.serialization.Serializable

private const val MinMessage = 30
private const val MinPrice = 100.0

@Serializable
internal data class OfferWords(val message: String = "", val price: Double = -1.0, val days: Double = 5.0)

/** A creator's offer for a post: how they would make it, for how much, how soon. The AI can write a first draft they edit */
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

    suspend fun coach() {
        val own = words.message.trim()
        // what is already typed tells the AI the angle the creator wants
        val a = Api.post<Advice>("/v1/ai-tools/proposal-coach", json("jobId" to jobId, "angle" to own.take(400)), timeout = 90_000)
        before = words.message.takeIf { own.isNotEmpty() }
        words = words.copy(message = a.message.take(2000))
        advice = a
        Session.refreshCredits()
    }

    fun undo() { before?.let { words = words.copy(message = it) }; before = null }

    suspend fun send() = try {
        Api.post<Unit>("/v1/market/jobs/$jobId/proposals", json("message" to words.message.trim(), "price" to words.price, "days" to words.days.coerceIn(1.0, 90.0)))
        true
    } catch (e: ApiException) {
        if (!e.needsProfile) throw e
        noProfile = true
        false
    }
}

@Composable
fun JobProposalScreen(route: MarketRoute.JobProposal) {
    val nav = LocalNav.current
    val page = resource("job", route.jobId, on = "jobs") { Api.get<JobPage>("/v1/market/jobs/${route.jobId}") }
    val draft = keptDraft("offer", { OfferWords() }, { _, w -> OfferDraft(route.jobId, w) }, { it.words })
    val send = action("send offer")
    val job = page.data?.job
    LaunchedEffect(job) {
        if (job != null && draft.words.price < 0) draft.words = draft.words.copy(price = job.fixedPrice ?: if (job.dealType == "barter" && job.budgetMax <= 0) 0.0 else if (job.budgetMin > 0) job.budgetMin else job.budgetMax)
    }
    val published = Session.creator?.status == "published" && !draft.noProfile
    val typed = draft.words.message.trim().length
    val priceOk = job != null && (draft.words.price >= MinPrice || job.dealType == "barter" && draft.words.price == 0.0)
    val leave = askBeforeLeaving(typed > 0 && published && !send.busy)

    FormPage(
        "ยื่นข้อเสนอ", onBack = leave,
        bottom = if (job == null) null else ({
            if (!published) PillButton("ไปที่โปรไฟล์ครีเอเตอร์", { nav.replace(HubRoute.HubProfile) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            else {
                send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
                PillButton(
                    if (send.busy) "กำลังส่ง" else "ส่งข้อเสนอ",
                    {
                        send.run {
                            if (draft.send()) {
                                Toasts.show("ส่งข้อเสนอแล้ว รอแบรนด์ตัดสินใจ")
                                Changes.tell("jobs", "proposals")
                                nav.back()
                            }
                        }
                    },
                    Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = typed >= MinMessage && priceOk, busy = send.busy,
                )
            }
        }),
    ) {
        Loaded(page, skeleton = { CardSkeletons(220.dp, 2) }) { p ->
            Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) {
                Column(Modifier.padding(horizontal = 4.dp)) {
                    Text(p.job.title, style = Type.Lg.medium)
                    Facts(p.job.brandName, p.job.pay, if (p.job.due.isEmpty()) null else "ส่งงาน ${thDate(p.job.due)}", color = Palette.N700)
                }
                if (!published) EdityCard { EmptyState("เปิดโปรไฟล์ครีเอเตอร์ก่อน แล้วค่อยยื่นข้อเสนอ", text = "นายจ้างจะเปิดดูช่องและผลงานของคุณก่อนตัดสินใจ", icon = DuoIcon.User) }
                else {
                    OfferMessageCard(draft, typed)
                    OfferPriceCard(p.job, draft, priceOk)
                }
            }
        }
    }
}

@Composable
private fun OfferMessageCard(draft: OfferDraft, typed: Int) {
    val coach = action("coach")
    EdityCard {
        TextArea(
            draft.words.message, { draft.words = draft.words.copy(message = it) }, label = "จะทำงานนี้ยังไง",
            placeholder = "เคยรีวิวสินค้าคล้ายกัน ช่องของฉันคนดูส่วนใหญ่เป็นใคร จะถ่ายแบบไหน",
            help = if (typed in 1 until MinMessage) "อีก ${MinMessage - typed} ตัวอักษร" else "คนดูของคุณเป็นใคร และจะเปิดคลิปแบบไหน",
            minLines = 5, maxLines = 14, maxLength = 2000, enabled = !coach.busy,
        )
        PillButton(if (coach.busy) "กำลังเขียน" else "ให้ AI ร่างให้", { coach.run { draft.coach() } }, Modifier.padding(top = 14.dp), kind = ButtonKind.Sky, busy = coach.busy)
        Text("AI อ่านประกาศกับโปรไฟล์ของคุณ ใช้เครดิตตามจริง แล้วคุณแก้ก่อนส่งได้", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
        CallError(coach.error, Modifier.padding(top = 10.dp))
        draft.advice?.takeIf { !it.sampleHook.isNullOrBlank() || draft.before != null }?.let { a ->
            Column(Modifier.padding(top = 12.dp).fillMaxWidth().background(Palette.NoteSky, Corner.field).padding(14.dp)) {
                if (!a.sampleHook.isNullOrBlank()) {
                    Text("ประโยคเปิดคลิปที่ลองใช้ได้", style = Type.Sm.medium)
                    Text("“${a.sampleHook}”", style = Type.Sm)
                }
                draft.before?.let { LinkButton("เอาข้อความเดิมของฉันกลับมา", draft::undo, Modifier.offset(x = (-8).dp)) }
            }
        }
    }
}

@Composable
private fun OfferPriceCard(job: JobPost, draft: OfferDraft, priceOk: Boolean) {
    val f = fees()
    val w = draft.words
    val price = w.price.coerceAtLeast(0.0)
    EdityCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (job.fixedPrice != null) Labelled("ค่าจ้าง", modifier = Modifier.weight(1f)) { NumberText(baht(job.fixedPrice), Modifier.heightIn(min = 52.dp).padding(top = 10.dp), style = Type.Xl.semibold) }
            else NumberField("ราคาที่เสนอ", price, { draft.words = w.copy(price = it) }, Modifier.weight(1f), suffix = "บาท")
            NumberField("ส่งร่างใน", w.days, { draft.words = w.copy(days = it) }, Modifier.weight(1f), suffix = "วัน", max = 90.0, ime = ImeAction.Done)
        }
        val ai = draft.advice?.suggestedPrice?.let { round(it) }
        if (job.fixedPrice == null && ai != null && ai >= MinPrice && ai != price) LinkButton("ใช้ราคาที่ AI แนะนำ ${baht(ai)}", { draft.words = w.copy(price = ai) }, Modifier.offset(x = (-8).dp))
        if (job.fixedPrice != null) Text("แบรนด์จ่ายล่วงหน้าไว้แล้ว ค่าจ้างเท่ากันทุกคน ถ้าแบรนด์รับข้อเสนอ งานเริ่มทันที", Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.Ink2)
        if (!priceOk) Text("ราคาอย่างน้อย ${baht(MinPrice)}", Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.Bad)
        else if (price > 0) {
            val pct = if (Session.user?.plan == "pro") f.creatorProPct else f.creatorPct
            val extra = if (job.editableHandoff == true) f.editableHandoffCreatorThb else 0.0
            Fill(Modifier.padding(top = 14.dp), PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
                PairRow("คุณจะได้รับ", baht(price - round(price * pct / 100) + extra), strong = true)
                Text("หลังหักค่าบริการ ${pct(pct)}" + if (extra > 0) " รวมค่าไฟล์โปรเจกต์ ${baht(extra)}" else "", style = Type.Sm, color = Palette.Ink2)
            }
        }
    }
}
