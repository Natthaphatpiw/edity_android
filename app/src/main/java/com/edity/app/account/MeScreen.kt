package com.edity.app.account

import android.provider.Settings
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.Waiting
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.MoreLink
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Text
import com.edity.app.design.loaded
import com.edity.app.hub.me.ComingUp
import com.edity.app.hub.me.CreatorTools
import com.edity.app.hub.me.EmployerTools
import com.edity.app.hub.me.MeHead
import com.edity.app.hub.me.MeMoney
import com.edity.app.hub.me.MeToolCard
import com.edity.app.hub.me.OpenForWork
import com.edity.app.hub.me.StepCard
import com.edity.app.hub.me.WaitingCard
import com.edity.app.hub.me.loadMe
import com.edity.app.hub.me.meGuest
import com.edity.app.hub.me.step
import com.edity.app.hub.me.upcoming
import com.edity.app.hub.me.waiting
import com.edity.app.hub.planner.Day
import com.edity.app.hub.planner.PlannerSums
import com.edity.app.hub.planner.open
import com.edity.app.hub.planner.plannerData
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.safety.Notices
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** The last tab: who I am, my money and credits, what waits for me, and the tools of both sides of the market */
@Composable
fun MeScreen() {
    val nav = LocalNav.current
    val user = Session.user
    if (user == null) return Page("ฉัน", onBack = null, actions = { RoundIconButton("ตั้งค่า", { nav.open(AccountRoute.Settings) }, icon = DuoIcon.Gear) }) { meGuest(nav) }

    val facts = resource("me", on = "orders") { loadMe() }
    val planner = plannerData()
    val creator = Session.creator
    // what is counted here changes on many other screens: read it again whenever the tab comes back
    LaunchedEffect(user.id) {
        if (facts.data != null) facts.reload()
        try { Waiting.refresh(now = true); Session.refresh() } catch (_: ApiException) { }
    }
    val sums = remember(planner.data) { planner.data?.let { PlannerSums(it, Day.thisMonth) } }
    val upcoming = remember(planner.data) { planner.data?.upcoming().orEmpty() }

    Page(
        "ฉัน", onBack = null,
        actions = { RoundIconButton("ตั้งค่าบัญชี", { nav.open(AccountRoute.Settings) }, icon = DuoIcon.Gear) },
        onRefresh = {
            coroutineScope {
                launch { planner.refresh() }
                launch { try { Waiting.refresh(now = true); Session.refresh() } catch (_: ApiException) { } }
                facts.refresh()
            }
        },
    ) {
        item("head") { MeHead(user, creator) }
        if (Waiting.notices > 0) item("notices") { Notices() }
        item("money") { MeMoney(user, sums, planner.loading, earns = creator != null) }
        loaded(facts, { EdityCard { SkeletonRows(4) } }) { f ->
            // someone who only hires is not pushed to sign up as a creator first
            val hires = f.isEmployer == true && creator == null
            val step = f.hub.step()
            val lines = f.waiting(sums)
            fun first() = if (step != null) item("step") { StepCard(step) } else if (creator != null) item("open") { OpenForWork(creator) } else Unit
            fun hiring() = item("hiring") {
                if (f.isEmployer == false) StartHiring() else MeToolCard("เครื่องมือนายจ้าง", EmployerTools) { MoreLink({ nav.open(EmployerRoute.EmployerHome) }, "หน้าหลัก") }
            }
            if (!hires) first()
            if (lines.isNotEmpty() || f.hub.profile.status == "published") item("waiting") { WaitingCard(lines) }
            if (hires) { hiring(); first() }
            if (creator != null || upcoming.isNotEmpty()) item("upcoming") { ComingUp(upcoming) }
            item("creating") { MeToolCard("เครื่องมือครีเอเตอร์", CreatorTools) }
            if (!hires) hiring()
        }
        item("account") {
            EdityCard(padding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                ListRow("ตั้งค่าบัญชี", icon = DuoIcon.Gear, onClick = { nav.open(AccountRoute.Settings) })
                Hairline()
                ListRow("ช่วยเหลือและติดต่อ", icon = DuoIcon.Help, onClick = { nav.open(AccountRoute.Support) })
            }
        }
    }
}

@Composable
private fun StartHiring() {
    val nav = LocalNav.current
    EdityCard {
        CardHead("อยากจ้างครีเอเตอร์")
        Text("ลงประกาศงาน ให้ AI ช่วยหาคน หรือจ้างหลายคนในแคมเปญเดียว เริ่มจากบอกว่าใครเป็นคนจ้าง", Modifier.padding(top = 4.dp), color = Palette.Ink2)
        PillButton("เริ่มใช้พื้นที่นายจ้าง", { nav.open(EmployerRoute.EmployerHome) }, Modifier.padding(top = 14.dp), kind = ButtonKind.Line)
    }
}
