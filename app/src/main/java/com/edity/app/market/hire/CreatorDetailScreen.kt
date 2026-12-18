package com.edity.app.market.hire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.generated.ClipTemplate
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.generated.CreatorProfile
import com.edity.app.core.generated.OrderReview
import com.edity.app.core.generated.PageInfo
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.media.shareText
import com.edity.app.core.net.Api
import com.edity.app.core.state.firstOf
import com.edity.app.core.state.resource
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.MenuItem
import com.edity.app.design.Notice
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.PlatformIcon
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.make.home.TemplateTile
import com.edity.app.market.order.draft
import com.edity.app.market.work.CardSkeletons
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.OtherPerson
import com.edity.app.safety.Reportable
import com.edity.app.safety.SafetyMenu
import com.edity.app.safety.removed
import com.edity.app.shared.ShareLink
import com.edity.app.shared.siteLink
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
internal class CreatorPage(
    val creator: CreatorProfile = CreatorProfile(),
    val services: List<ServiceCard> = emptyList(),
    val reviews: List<OrderReview> = emptyList(),
    val reviewsPage: PageInfo = PageInfo(),
    val templates: List<ClipTemplate> = emptyList(),
    /** the signed-in account owns this profile */
    val mine: Boolean = false,
    val saved: Boolean = false,
) {
    val closed get() = creator.availability == "closed"
    /** lowest price known for one clip */
    val rate get() = if (creator.rateFrom > 0) creator.rateFrom else services.filter { !it.removed }.minOfOrNull { it.startingPrice } ?: 0.0
    /** the part of the profile the star works with */
    val card get() = CreatorCard(id = creator.id, handle = creator.handle, name = creator.name, avatar = creator.avatar, saved = saved)
}

/** A creator as an employer sees them: the person and their numbers, the work, what they sell, where they post */
@Composable
fun CreatorDetailScreen(route: MarketRoute.CreatorDetail) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val page = resource("creator", route.id, on = "services") { Api.get<CreatorPage>("/v1/market/creators/${route.id}") }
    var pick by rememberSaveable { mutableStateOf<String?>(null) }
    val d = page.data
    fun packages(d: CreatorPage) = nav.open(MarketRoute.ServiceDetail(pick ?: (d.services.firstOrNull { !it.removed } ?: d.services[0]).id))
    Page(
        "ครีเอเตอร์", state = list, onRefresh = page::refresh,
        actions = {
            val c = d?.creator
            val shared = c != null && !c.demo && c.status == "published"
            if (shared && d.mine) ShareLink("/hire/creators/${c.handle}", c.name)
            if (c != null && !d.mine) {
                SaveStar(d.card, raised = true)
                SafetyMenu(
                    Reportable("user", c.id, c.name), "รายงานโปรไฟล์นี้", OtherPerson(c.id, c.name).takeIf { !c.demo },
                    more = if (shared) listOf(MenuItem("แชร์โปรไฟล์นี้", glyph = Glyph.Share) { context.shareText(siteLink("/hire/creators/${c.handle}"), c.name) }) else emptyList(),
                ) { nav.back() }
            }
        },
        bottom = if (d == null || d.services.isEmpty() || d.closed || d.mine) null else ({
            if (pick != null || d.services.size == 1) PillButton("ดูแพ็กเกจ", { packages(d) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            else PillButton("ดูบริการและราคา เริ่มต้น ${baht(d.rate)}", { scope.launch { list.animateScrollToItem(if (d.creator.portfolio.isEmpty()) 1 else 2) } }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        }),
    ) {
        loaded(page, skeleton = { CardSkeletons(240.dp) }) { p ->
            val c = p.creator
            if (p.mine) item(key = "mine") {
                val draft = c.status == "draft"
                Notice(if (draft) "โปรไฟล์นี้ยังเป็นฉบับร่าง มีแค่คุณที่เห็นหน้านี้" else "นี่คือโปรไฟล์ของคุณ แบบที่นายจ้างเห็น", action = if (draft) "กรอกต่อ" else "แก้ไขโปรไฟล์", onAction = { nav.open(HubRoute.HubProfile) })
            }
            item(key = "person") { CreatorPerson(c) }
            if (c.portfolio.isNotEmpty()) item(key = "work") { CreatorWorks(c) }
            item(key = "services") { CreatorServices(p, pick ?: p.services.singleOrNull()?.id, { pick = it }) { packages(p) } }
            if (c.platforms.isNotEmpty()) item(key = "channels") { CreatorChannels(c) }
            item(key = "record") { WorkRecordCard(c) }
            if (p.templates.isNotEmpty()) item(key = "templates") {
                EdityCard {
                    CardHead("เทมเพลตที่ขาย")
                    TileGrid(p.templates, Modifier.padding(top = 14.dp), narrow = 130.dp) { t, m -> TemplateTile(t, m) { nav.open(MakeRoute.TemplateDetail(t.id)) } }
                }
            }
            item(key = "reviews") { ReviewsCard(c.id, remember(p) { firstOf(p.reviews, p.reviewsPage) }) }
        }
    }
}

@Composable
private fun CreatorWorks(c: CreatorProfile) {
    EdityCard {
        CardHead("ผลงาน")
        // a sample has no clips: only what they are called
        if (c.demo) c.portfolio.forEachIndexed { i, p ->
            if (i > 0) Hairline()
            Row(Modifier.semantics(mergeDescendants = true) {}.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                PlatformIcon(p.platform, size = 22.dp)
                Text(p.title, Modifier.weight(1f))
                NumberText("${count(p.views)} วิว", style = Type.Sm, color = Palette.Ink2)
            }
        } else PortfolioGrid(c.portfolio, Modifier.padding(top = 14.dp))
    }
}
