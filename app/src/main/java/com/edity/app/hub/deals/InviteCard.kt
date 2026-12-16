package com.edity.app.hub.deals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.Waiting
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CampaignGoals
import com.edity.app.core.generated.CampaignInvite
import com.edity.app.core.generated.CampaignMemberStatuss
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.action
import com.edity.app.design.Avatar
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.Heading
import com.edity.app.design.NumberText
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.hub.planner.done
import com.edity.app.market.BriefFacts
import com.edity.app.market.Fact
import com.edity.app.market.Folded
import com.edity.app.market.Wish
import com.edity.app.market.WrittenBrief
import com.edity.app.market.adRights
import com.edity.app.market.fees
import com.edity.app.market.pct
import com.edity.app.shared.CallError
import com.edity.app.shared.Facts
import com.edity.app.shared.NumberField
import kotlin.math.roundToLong
import kotlinx.serialization.Serializable

/** one invitation to a campaign: who asks, what for, what it pays, and the two answers */
@Composable
internal fun InviteCard(i: CampaignInvite, answer: (yes: Boolean) -> Unit) {
    val c = i.campaign
    val price = i.price ?: c.budgetPerCreator
    val brief = remember(c.brief) { WrittenBrief(c.brief) }
    EdityCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(c.brandName, null, size = 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${c.brandName} ชวนเมื่อ ${thDate(i.createdAt)}", style = Type.Sm, color = Palette.Ink2)
                Heading(c.title, style = Type.Lg.semibold)
                if (c.productName.isNotEmpty()) Text("สินค้า: ${c.productName}", style = Type.Sm)
            }
        }
        if (price > 0) Row(Modifier.padding(top = 12.dp).semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberText(baht(price), Modifier.alignByBaseline(), style = Type.Xl2)
            Text(if (i.fixedPrice) "แบรนด์จ่ายไว้แล้ว" else if (i.price != null) "ราคาที่คุณเสนอ" else "งบต่อคน", Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
        }
        if (i.note.isNotEmpty()) Fill(Modifier.padding(top = 12.dp)) { Text(i.note) }
        Facts(
            Labels.jobGoal[c.goal], c.platforms.mapNotNull { Labels.platforms[it] }.joinToString(", "), "ส่งร่างใน ${c.days.whole} วัน", if (c.sendsProduct) "แบรนด์ส่งสินค้าให้" else null,
            if (c.sparkAdsDays > 0) adRights(c.sparkAdsDays) else null, if (c.threeHooks) Wish.ThreeHooks else null, if (c.editableHandoff) "ขอไฟล์โปรเจกต์" else null, modifier = Modifier.padding(top = 12.dp),
        )
        if (c.details.isNotEmpty() || c.evergreen || c.threeHooks || c.agreementText.isNotEmpty()) Folded("อ่านรายละเอียดงาน", Modifier.padding(top = 6.dp)) {
            Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (brief.isEmpty && c.details.isNotEmpty()) Text(c.details)
                BriefFacts(brief, evergreen = c.evergreen, threeHooks = c.threeHooks)
                if (c.agreementText.isNotEmpty()) Fact("ข้อตกลงเพิ่มเติมจากแบรนด์", c.agreementText)
            }
        }
        if (i.status == CampaignMemberStatuss.INVITED) Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("ไม่สะดวก", { answer(false) }, Modifier.weight(1f), kind = ButtonKind.Line, size = ButtonSize.Large)
            PillButton("สนใจรับงาน", { answer(true) }, Modifier.weight(1f), size = ButtonSize.Large)
        } else Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val waits = i.status == CampaignMemberStatuss.APPLIED
            Tag(if (waits) "ตอบรับแล้ว รอแบรนด์ตกลงจ้าง" else Labels.campaignMemberStatus[i.status].orEmpty(), tone = if (waits) TagTone.Sky else TagTone.Plain)
            if (waits) PillButton("เปลี่ยนใจ ไม่รับ", { answer(false) }, kind = ButtonKind.Line)
            if (i.status == CampaignMemberStatuss.DECLINED) PillButton("เปลี่ยนใจ สนใจรับ", { answer(true) }, kind = ButtonKind.Line)
        }
    }
}

@Serializable
private data class InviteAnswered(val status: String = "", val price: Double? = null)

/** yes with a price, or no with a word about why */
@Composable
internal fun InviteAnswer(open: Boolean, i: CampaignInvite, yes: Boolean, onClose: () -> Unit, done: (status: String, price: Double?) -> Unit) {
    val c = i.campaign
    var price by rememberSaveable(i.id) { mutableDoubleStateOf(i.price ?: c.budgetPerCreator) }
    var message by rememberSaveable(i.id, yes) { mutableStateOf("") }
    val act = action("answer invite")
    val fees = fees()
    val rate = if (Session.user?.plan == "pro") fees.creatorProPct else fees.creatorPct
    val extra = if (c.editableHandoff) fees.editableHandoffCreatorThb else 0.0
    val barter = c.goal == CampaignGoals.BARTER && price == 0.0
    BottomSheet(
        open, { if (!act.busy) { act.error = null; onClose() } }, if (yes) "ตอบรับคำชวน" else "ตอบว่าไม่สะดวก", help = if (yes) "${c.brandName}: ${c.title}" else "บอกเหตุผลสั้น ๆ ได้ แบรนด์จะได้ชวนใหม่คราวหน้า",
        bottom = {
            CallError(act.error)
            PillButton(if (act.busy) "กำลังส่ง" else if (yes) "ส่งให้แบรนด์" else "ตอบแบรนด์", {
                act.run {
                    val r = Api.post<InviteAnswered>("/v1/hub/invites/${i.id}", json("accept" to yes, "message" to message.trim(), "price" to if (yes && price > 0) price else null))
                    done(r.status, r.price)
                    onClose()
                    Toasts.show(if (r.status == CampaignMemberStatuss.DECLINED) "ตอบแบรนด์แล้ว" else "ส่งให้แบรนด์แล้ว")
                    Waiting.refresh(now = true)
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = !yes || barter || price >= 100, busy = act.busy)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (yes) {
                if (i.fixedPrice) Fill { Text("ค่าจ้าง ${baht(c.budgetPerCreator)} แบรนด์จ่ายไว้ล่วงหน้าแล้ว", style = Type.Base.medium) }
                else NumberField(
                    "ราคาของคุณ", price, { price = it }, suffix = "บาท", help = if (c.budgetPerCreator > 0) "แบรนด์ตั้งงบไว้ ${baht(c.budgetPerCreator)} ต่อคน เสนอต่างจากนี้ได้" else null,
                    error = if (!barter && price > 0 && price < 100) "ราคาอย่างน้อย ฿100" else null,
                )
                if (price >= 100) Column {
                    PairRow("คุณจะได้รับ", baht(price - (price * rate / 100).roundToLong() + extra), strong = true)
                    Text("หลังหักค่าบริการ ${pct(rate)}" + if (extra > 0) " รวมค่าไฟล์โปรเจกต์ ${baht(extra)}" else "", style = Type.Sm, color = Palette.Ink2)
                }
            }
            TextArea(message, { message = it }, label = "ข้อความถึงแบรนด์ (ไม่บังคับ)", placeholder = if (yes) "จะเปิดคลิปแบบไหน ถ่ายได้ช่วงไหน" else "", minLines = 3, maxLines = 8, maxLength = 1000)
            if (yes) Text("ยังไม่ใช่การเริ่มงาน แบรนด์ตกลงจ้างและเงินเข้า Safe Pay แล้วงานจะขึ้นใน “งานที่กำลังทำ”", style = Type.Sm, color = Palette.Ink2)
        }
    }
}
