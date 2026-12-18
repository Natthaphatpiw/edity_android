package com.edity.app.hub.me

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.CreatorProfile
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlanIds
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerKinds
import com.edity.app.core.generated.User
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.core.state.Action
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.ChipFlow
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.ListRow
import com.edity.app.design.MoreLink
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Skeleton
import com.edity.app.design.SkyCard
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.Tick
import com.edity.app.design.Type
import com.edity.app.design.VerifiedName
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.employer.campaign.name
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.Day
import com.edity.app.hub.planner.PlannerEntry
import com.edity.app.hub.planner.PlannerSums
import com.edity.app.hub.planner.day
import com.edity.app.hub.planner.open
import com.edity.app.make.home.creditLabel
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.Facts
import kotlinx.serialization.json.JsonElement

/** who is signed in, and the way to the page others see */
@Composable
internal fun MeHead(user: User, creator: CreatorProfile?) {
    val nav = LocalNav.current
    val open = creator?.status == "published"
    Row(
        Modifier.fillMaxWidth().pressRow { nav.open(if (creator == null) AccountRoute.Settings else if (open) MarketRoute.CreatorDetail(creator.handle) else HubRoute.HubProfile) }.padding(start = 4.dp).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(creator?.name ?: user.name, creator?.avatar ?: user.image, size = 68.dp)
        Column(Modifier.weight(1f)) {
            VerifiedName(creator?.name ?: user.name, creator?.verified == true, style = Type.Xl)
            Text(if (creator == null) user.email else if (open) "ดูแบบที่นายจ้างเห็น" else "ฉบับร่าง ยังไม่มีใครเห็น", style = Type.Sm, color = Palette.N700, maxLines = 1)
            Text(if (user.plan == PlanIds.PRO) "Pro" + user.planUntil?.ifEmpty { null }?.let { " ถึง ${thDate(it)}" }.orEmpty() else "แพ็กเกจฟรี", style = Type.Sm, color = Palette.N700)
        }
        Icon(Glyph.Next, size = 18.dp, tint = Palette.N700)
    }
}

/** The month's money and the credits left, on the one sky card of the tab. [earns]: a creator sees the month first even at zero */
@Composable
internal fun MeMoney(user: User, sums: PlannerSums?, reading: Boolean, earns: Boolean) {
    val nav = LocalNav.current
    val month = if (sums != null) earns || sums.paidTotal + sums.waitingTotal > 0 else earns && reading
    SkyCard {
        if (month) {
            Row(Modifier.fillMaxWidth().pressRow(label = "เปิดการเงินและภาษี") { nav.open(HubRoute.Finance) }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("รายรับเดือนนี้", style = Type.Sm, color = Palette.N700)
                    if (sums == null) Skeleton(Modifier.padding(vertical = 6.dp).size(150.dp, 32.dp)) else {
                        NumberText(baht(sums.paidTotal), style = Type.Xl3)
                        Text(if (sums.waitingTotal > 0) "รอรับอีก ${baht(sums.waitingTotal)}" else "ไม่มียอดที่รอรับ", style = Type.Base.medium.tabular)
                    }
                    Text("นับจากแพลนเนอร์และออเดอร์บน Edity", style = Type.Sm, color = Palette.N700)
                }
                Duo(DuoIcon.Wallet, Modifier.padding(top = 4.dp), size = 34.dp)
            }
            Spacer(Modifier.padding(vertical = 12.dp).fillMaxWidth().height(1.dp).background(Palette.Sky2))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).pressRow { nav.open(AccountRoute.Credits) }.heightIn(min = 48.dp), verticalArrangement = Arrangement.Center) {
                Text("เครดิต AI", style = Type.Sm, color = Palette.N700)
                NumberText(creditLabel(user), style = if (month) Type.Lg.semibold else Type.Xl2)
            }
            if (AppConfig.now.features.digitalSales) PillButton("เติมเครดิต", { nav.open(AccountRoute.Credits) }, kind = ButtonKind.Line)
        }
    }
}

/** the first step that is still missing, with what is done of it */
@Composable
internal fun StepCard(step: MeStep) {
    val nav = LocalNav.current
    EdityCard {
        CardHead(step.title)
        Text(step.text, Modifier.padding(top = 4.dp), color = Palette.Ink2)
        step.missing?.let { missing ->
            Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Labels.profileField.forEach { (key, name) ->
                    val done = key !in missing
                    Row(Modifier.semantics(mergeDescendants = true) { stateDescription = if (done) "ครบแล้ว" else "ยังไม่ครบ" }, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tick(done = done)
                        Text(name, color = if (done) Palette.Ink2 else Palette.Ink)
                    }
                }
            }
        }
        PillButton(step.button, { nav.open(step.to) }, Modifier.fillMaxWidth().padding(top = 16.dp), size = ButtonSize.Large)
    }
}

/** whether employers may send work now. Off means "ปิดรับงานชั่วคราว" on the public page */
@Composable
internal fun OpenForWork(creator: CreatorProfile) {
    var now by remember(creator.availability) { mutableStateOf(creator.availability) }
    val save = action("availability")
    fun set(to: String) {
        if (to == now || save.busy) return
        val was = now
        now = to
        save.run(Action.WORD) {
            try {
                Api.put<JsonElement>("/v1/hub/profile", json("availability" to to))
                Changes.tell("profile")
                Session.refresh()
            } catch (e: ApiException) { now = was; throw e }
        }
    }
    EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)) {
        SwitchRow("เปิดรับงาน", now != "closed", { set(if (it) "open" else "closed") }, sub = Labels.availability[now], saved = save.done)
        if (now != "closed") ChipFlow(Labels.availability.toList().filter { it.first != "closed" }, { it == now }, ::set, Modifier.padding(bottom = 10.dp, top = 4.dp))
        save.error?.let { Notice(it.message, Modifier.padding(bottom = 10.dp), NoticeTone.Bad) }
    }
}

@Composable
internal fun WaitingCard(lines: List<WaitingLine>, published: Boolean = true) {
    val nav = LocalNav.current
    EdityCard {
        CardHead("รอคุณอยู่")
        if (lines.isEmpty()) Text("ไม่มีอะไรค้าง" + if (published) " ลองดูงานจากแบรนด์ หรือวางแผนคลิปถัดไปในแพลนเนอร์" else "", Modifier.padding(top = 6.dp), color = Palette.Ink2)
        else Column(Modifier.padding(top = 6.dp)) {
            lines.forEachIndexed { i, l ->
                if (i > 0) Hairline()
                ListRow(l.text, icon = l.icon, badge = if (l.presses) l.count else 0, value = if (l.presses) null else "${l.count}", onClick = { nav.open(l.to) })
            }
        }
    }
}

/** the next things in the planner, by day */
@Composable
internal fun ComingUp(items: List<PlannerItem>) {
    val nav = LocalNav.current
    EdityCard {
        CardHead("ที่จะถึงในแพลนเนอร์") { MoreLink({ nav.open(HubRoute.Planner()) }, "เปิด") }
        if (items.isEmpty()) {
            Text("ยังไม่มีรายการที่ลงวันไว้", Modifier.padding(top = 6.dp), color = Palette.Ink2)
            LinkButton("จดไอเดียหรืองานแรก", { nav.open(HubRoute.PlannerItem()) }, Modifier.offset(x = (-8).dp))
        }
        items.forEachIndexed { i, item ->
            if (i > 0) Hairline()
            val today = item.day == Day.today
            val parts = thDate(item.day).split(' ')
            Row(Modifier.fillMaxWidth().pressRow { nav.open(HubRoute.PlannerItem(item.id)) }.heightIn(min = 60.dp).padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.widthIn(min = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    NumberText(parts.first(), style = Type.Xl)
                    Text(if (today) "วันนี้" else parts.getOrElse(1) { "" }, style = Type.Xs, color = if (today) Palette.Bad else Palette.Ink2)
                }
                Spacer(Modifier.size(4.dp, 34.dp).background(PlannerEntry(item).kind.mark, Corner.pill))
                Column(Modifier.weight(1f)) {
                    Text(item.title, style = Type.Base.medium, maxLines = 2)
                    Facts(item.time, item.brand, Labels.plannerStatus[item.status].takeIf { item.kind != PlannerKinds.INCOME })
                }
            }
        }
    }
}
