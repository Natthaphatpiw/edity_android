package com.edity.app.market.hire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.generated.CreatorProfile
import com.edity.app.core.generated.EmployerPlanInfo
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.OrderReview
import com.edity.app.core.generated.OrderReviewScores
import com.edity.app.core.generated.PageInfo
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.generated.ServicePackage
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.firstOf
import com.edity.app.core.state.resource
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Icon
import com.edity.app.design.NetImage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.PlatformIcon
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.market.PersonName
import com.edity.app.market.fees
import com.edity.app.market.order.OrderView
import com.edity.app.market.order.post
import com.edity.app.market.pct
import com.edity.app.market.work.CardSkeletons
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.OtherPerson
import com.edity.app.safety.RemovedNote
import com.edity.app.safety.Reportable
import com.edity.app.safety.SafetyMenu
import com.edity.app.safety.removed
import com.edity.app.shared.RatingText
import com.edity.app.shared.ShareLink
import com.edity.app.shared.jsonSaver
import kotlinx.serialization.Serializable

@Serializable
private class ServicePage(
    val service: ServiceCard = ServiceCard(),
    val creator: CreatorProfile = CreatorProfile(),
    /** of everything this creator did, not of this service alone */
    val reviews: List<OrderReview> = emptyList(),
    val reviewsPage: PageInfo = PageInfo(),
    /** the averages over all of them; null without any */
    val reviewScores: OrderReviewScores? = null,
    val more: List<ServiceCard> = emptyList(),
    val similar: List<ServiceCard> = emptyList(),
    val mine: Boolean = false,
) {
    /** the public profile leaves the owner's account id out, so profiles are compared too */
    val own get() = mine || Session.user?.creatorId == creator.id
}

@Serializable private class Plans(val plan: String = "", val plans: Map<String, EmployerPlanInfo> = emptyMap())

/** One service: who makes it, the packages to choose between, what to add, and what it all comes to */
@Composable
fun ServiceDetailScreen(route: MarketRoute.ServiceDetail) {
    val nav = LocalNav.current
    val page = resource("service", route.id, on = "services") { Api.get<ServicePage>("/v1/market/services/${route.id}") }
    // brands on a paid plan pay a smaller fee
    val plan = if (Session.signedIn) resource("employer plan", on = "employer plan") { Api.get<Plans>("/v1/employer/plan") }.data else null
    val fees = fees()
    val pct = plan?.plans?.get(plan.plan)?.buyerFeePct ?: fees.buyerPct
    var pick by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(ServicePick()) }
    val hire = action("hire")
    val d = page.data
    val chosen = d?.let { pick.packageOf(it.service) }

    fun go(s: ServiceCard, p: ServicePackage) = hire.run {
        val made = Api.post<OrderView>("/v1/market/orders", pick.body(s, p))
        Changes.tell("orders")
        nav.open(MarketRoute.OrderRoom(made.order.id))
    }

    Page(
        "บริการ", onRefresh = page::refresh,
        actions = if (d == null) null else ({
            if (!d.creator.demo && !d.service.removed && d.service.status == "published") ShareLink("/hire/services/${d.service.id}", d.service.title)
            if (!d.own) SafetyMenu(Reportable("service", d.service.id, d.service.title), "รายงานบริการนี้", OtherPerson(d.creator.id, d.creator.name).takeIf { !d.creator.demo }) { nav.back() }
        }),
        bottom = if (d == null || d.own || chosen == null) null else ({
            hire.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
            if (Session.signedIn) PillButton("จ้าง ${baht(pick.total(chosen, fees, pct))}", { go(d.service, chosen) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = hire.busy)
            else PillButton("เข้าสู่ระบบเพื่อจ้าง", { nav.withAccount("จ้างครีเอเตอร์") {} }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        }),
    ) {
        loaded(page, skeleton = { CardSkeletons(230.dp) }) { p ->
            val s = p.service
            if (s.removed) item(key = "removed") { RemovedNote("service") }
            item(key = "head") { ServiceHead(s, p.creator) { nav.open(MarketRoute.CreatorDetail(p.creator.handle)) } }
            item(key = "packages") { ServicePackages(s, pick, p.own) { pick = it } }
            pick.packageOf(s)?.let { x -> item(key = "total") { ServiceTotal(x, pick, pct, p.own) } }
            item(key = "about") {
                EdityCard {
                    CardHead("รายละเอียดงาน")
                    SelectionContainer(Modifier.padding(top = 8.dp)) { Text(s.description) }
                    FlowRow(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("ลงที่", style = Type.Sm, color = Palette.Ink2)
                        s.platforms.forEach { PlatformName(it) }
                    }
                }
            }
            if (s.faq.isNotEmpty()) item(key = "faq") {
                EdityCard {
                    CardHead("คำถามที่พบบ่อย")
                    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        s.faq.forEach { f -> Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { Text(f.q, style = Type.Base.medium); Text(f.a, color = Palette.Ink2) } }
                    }
                }
            }
            item(key = "reviews") { ReviewsCard(p.creator.id, remember(p) { firstOf(p.reviews, p.reviewsPage) }, p.reviewScores) }
            item(key = "record") { WorkRecordCard(p.creator, person = true) }
            val near = p.more.ifEmpty { p.similar }.take(4)
            if (near.isNotEmpty()) item(key = "near") {
                EdityCard {
                    CardHead(if (p.more.isEmpty()) "บริการใกล้เคียง" else "บริการอื่นของ ${p.creator.name}")
                    near.forEachIndexed { i, x -> if (i > 0) Hairline(); ServiceRow(x, named = p.more.isEmpty()) { nav.open(MarketRoute.ServiceDetail(x.id)) } }
                }
            }
        }
    }
}

/** the mark of a channel and its name */
@Composable
internal fun PlatformName(id: String) = Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
    PlatformIcon(id, size = 16.dp)
    Text(Labels.platforms[id].orEmpty(), style = Type.Sm)
}

@Composable
private fun ServiceHead(s: ServiceCard, c: CreatorProfile, onCreator: () -> Unit) {
    EdityCard {
        Heading(s.title, style = Type.Xl2)
        Row(Modifier.padding(top = 12.dp).fillMaxWidth().pressRow(label = "ดูโปรไฟล์", onClick = onCreator).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(c.name, c.avatar, size = 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PersonName(c.name, c.verified, c.demo)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(Labels.levelLabel[c.level].orEmpty(), style = Type.Sm, color = Palette.Ink2)
                    RatingText(s.rating, s.reviewCount)
                }
            }
            Icon(Glyph.Next, size = 18.dp, tint = Palette.N400)
        }
        // a sample has no pictures of its own
        if (!c.demo && s.cover.isNotEmpty()) NetImage(s.cover, Modifier.padding(top = 14.dp).fillMaxWidth().aspectRatio(16f / 9f), shape = Corner.field)
        if (!c.demo && c.portfolio.isNotEmpty()) PortfolioStrip(c.portfolio, Modifier.padding(top = 14.dp))
    }
}
