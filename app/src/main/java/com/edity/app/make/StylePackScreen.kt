package com.edity.app.make

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.generated.StylePack
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.ListRow
import com.edity.app.design.Page
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Skeleton
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.highlights
import com.edity.app.make.cut.plainWords
import com.edity.app.make.cut.quietly
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.studio.StyleLines
import com.edity.app.make.styles.PackFace
import com.edity.app.make.styles.WatchSample
import com.edity.app.make.styles.cutWith
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.RemovedNote
import com.edity.app.safety.Reportable
import com.edity.app.safety.SafetyMenu
import com.edity.app.safety.removed
import com.edity.app.shared.CallError
import kotlinx.serialization.Serializable

@Serializable
private class OnePack(val pack: StylePack = StylePack())

/** One style of another creator: how clips look with it, and the way to have it */
@Composable
fun StylePackScreen(route: MakeRoute.StylePack) {
    val nav = LocalNav.current
    val page = resource("pack", route.id, on = "packs") { Api.get<OnePack>("/v1/style-packs/${route.id}").pack }
    val claim = action("claim")
    val drop = action("drop")
    var leaving by rememberSaveable { mutableStateOf(false) }
    var watching by rememberSaveable { mutableStateOf<String?>(null) }
    var paying by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!paying) return@LaunchedEffect
        paying = false
        Changes.tell("packs", "memory")
        quietly { CutDesk.loadMemory() }
    }

    Page(
        page.data?.title ?: "สไตล์ตัดต่อ",
        onRefresh = page::refresh,
        actions = page.data?.takeIf { !it.removed && it.authorId != Session.user?.id }?.let { p -> { SafetyMenu(Reportable("style_pack", p.id, p.title), "รายงาน Style Pack นี้", person = null) } },
        bottom = page.data?.let { p ->
            {
                CallError(claim.error)
                val own = p.authorId == Session.user?.id
                when {
                    // whoever has it keeps it, so one that people have cannot be deleted
                    own && p.removed -> if (p.sales <= 0) PillButton("ลบ", { leaving = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Danger, size = ButtonSize.Large)
                    own -> PillButton("แก้ไข", { nav.open(MakeRoute.StyleShare(p.id)) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
                    p.owned == true -> PillButton("ใช้ในสตูดิโอ", { nav.cutWith(p) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                    !Session.signedIn -> PillButton("เข้าสู่ระบบเพื่อรับสไตล์", { nav.withAccount("รับสไตล์นี้") { } }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                    p.price <= 0 -> PillButton(if (claim.busy) "กำลังเก็บ" else "เก็บฟรี", {
                        claim.run {
                            Api.post<Unit>("/v1/style-packs/${p.id}/claim")
                            page.data = p.copy(owned = true)
                            Toasts.show("เก็บไว้ในสไตล์ของฉันแล้ว")
                            Changes.tell("packs", "memory")
                            quietly { CutDesk.loadMemory() }
                        }
                    }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = claim.busy)
                    sellsHere -> {
                        PillButton("ซื้อ ${baht(p.price)}", { paying = true; nav.open(MarketRoute.Checkout("style_pack", p.id)) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                        Text("จ่ายครั้งเดียว เก็บไว้ในบัญชีตลอด", Modifier.fillMaxWidth(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
                    }
                }
            }
        },
    ) {
        loaded(page, skeleton = { Skeleton(Modifier.fillMaxWidth().aspectRatio(9f / 10), Corner.card) }) { p ->
            val both = !p.sampleBefore.isNullOrEmpty() && !p.sampleAfter.isNullOrEmpty()
            if (p.removed) item(key = "removed") { RemovedNote("style_pack") }
            item(key = "face") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PackFace(p, (if (both) Modifier.fillMaxWidth().aspectRatio(9f / 8) else Modifier.height(380.dp).aspectRatio(9f / 16, matchHeightConstraintsFirst = true)), large = true) { watching = it }
                }
            }
            item(key = "words") {
                EdityCard {
                    if (p.description.isNotBlank()) Text(p.description, Modifier.padding(bottom = 10.dp))
                    val about = plainWords(p.summary.orEmpty())
                    if (about.isNotBlank() && !p.sampleAfter.isNullOrEmpty() && about != p.description) Text(about, Modifier.padding(bottom = 10.dp), style = Type.Sm, color = Palette.Ink2)
                    p.dna?.let { StyleLines(null, it.highlights) }
                    if (p.authorHandle.isEmpty()) PairRow("โดย", p.authorName)
                    else ListRow("โดย @${p.authorHandle}", onClick = { nav.open(MarketRoute.CreatorDetail(p.authorHandle)) })
                    if (p.sales > 0) PairRow("ใช้แล้ว", "${count(p.sales)} คน")
                }
            }
        }
    }
    page.data?.let { DropPack(it, leaving, { leaving = false }, drop) }
    WatchSample(watching) { watching = null }
}
