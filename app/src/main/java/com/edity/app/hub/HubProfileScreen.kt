package com.edity.app.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.edity.app.core.generated.HubProfile
import com.edity.app.core.generated.Labels
import com.edity.app.core.media.shareText
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.FormPage
import com.edity.app.design.Glyph
import com.edity.app.design.Labelled
import com.edity.app.design.Loaded
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.employer.campaign.name
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.hub.profile.ProfileAudience
import com.edity.app.hub.profile.ProfileChannels
import com.edity.app.hub.profile.ProfileChecklist
import com.edity.app.hub.profile.ProfileContact
import com.edity.app.hub.profile.ProfileDraft
import com.edity.app.hub.profile.ProfileIdentity
import com.edity.app.hub.profile.ProfileWork
import com.edity.app.market.FormCard
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.ChipPicks
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.jsonSaver
import com.edity.app.shared.siteLink

/** the creator's own page as employers read it, field by field, with what is still missing before it can open */
@Composable
fun HubProfileScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val profile = resource("profile", on = "profile") { Api.get<HubProfile>("/v1/hub/profile") }
    var draft by rememberSaveable(stateSaver = jsonSaver<ProfileDraft?>()) { mutableStateOf(null) }
    var saved by rememberSaveable(stateSaver = jsonSaver<ProfileDraft?>()) { mutableStateOf(null) }
    var menu by remember { mutableStateOf(false) }
    var hiding by rememberSaveable { mutableStateOf(false) }
    val p = profile.data
    LaunchedEffect(p) { if (p != null && draft == saved) ProfileDraft.of(p, Session.user).let { draft = it; saved = it } }
    val f = draft
    val dirty = f != null && f != saved
    val published = p?.creator?.status == "published"
    val handle = p?.creator?.handle.orEmpty()
    val leave = askBeforeLeaving(dirty)
    val save = action("save profile")
    val change: (ProfileDraft) -> Unit = { draft = it }

    fun send(publish: Boolean? = null) = save.run {
        val now = Api.put<HubProfile>("/v1/hub/profile", (draft ?: return@run).body(publish))
        ProfileDraft.of(now, Session.user).let { draft = it; saved = it }
        profile.data = now
        hiding = false
        if (publish != null) Toasts.show(if (publish) "เปิดโปรไฟล์แล้ว นายจ้างค้นเจอได้" else "ซ่อนโปรไฟล์แล้ว")
        Changes.tell("profile")
        Session.refresh()
    }
    val look = { if (handle.isNotEmpty()) nav.open(MarketRoute.CreatorDetail(handle)) }

    FormPage(
        if (published) "โปรไฟล์ครีเอเตอร์" else "ลงทะเบียนครีเอเตอร์", onBack = leave,
        actions = if (!published) null else ({
            Box {
                RoundIconButton("ตัวเลือกของโปรไฟล์", { menu = true }, glyph = Glyph.MoreVertical)
                Menu(menu, { menu = false }, listOf(
                    MenuItem("ดูแบบที่นายจ้างเห็น", glyph = Glyph.Eye, onClick = look),
                    MenuItem("ส่งต่อลิงก์โปรไฟล์", glyph = Glyph.Share) { context.shareText(siteLink("/hire/creators/$handle"), p?.creator?.name) },
                    MenuItem("ซ่อนโปรไฟล์ชั่วคราว", glyph = Glyph.EyeOff) { hiding = true },
                ))
            }
        }),
        bottom = if (f == null) null else ({
            if (!hiding) CallError(save.error)
            if (published) {
                if (dirty || save.done) PillButton(if (save.busy) "กำลังบันทึก" else "บันทึก", { send() }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy, done = save.done)
                else PillButton("ดูแบบที่นายจ้างเห็น", look, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            } else {
                if (f.missing.isNotEmpty()) Text("เหลืออีก ${f.missing.size} ข้อก่อนเปิดโปรไฟล์ได้", style = Type.Sm, color = Palette.Ink2)
                PillButton(if (save.busy) "กำลังบันทึก" else "บันทึกและเปิดโปรไฟล์", { send(true) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = f.missing.isEmpty(), busy = save.busy && f.missing.isEmpty())
                if (dirty || save.done) PillButton("บันทึกฉบับร่าง", { send() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, busy = save.busy && f.missing.isNotEmpty(), enabled = !save.busy, done = save.done)
            }
        }),
    ) {
        Loaded(profile, skeleton = { EdityCard { SkeletonRows(5) } }) {
            if (f == null) return@Loaded
            Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) {
                ProfileChecklist(f.missing, published)
                ProfileIdentity(f, handle, change)
                FormCard("แนวคอนเทนต์", sub = "นายจ้างกรองหาครีเอเตอร์จากสองอย่างนี้ เลือกเฉพาะที่ทำจริง") {
                    Labelled("หมวดที่ทำ", count = "${f.categories.size}/4") { ChipPicks(Labels.marketCategories, f.categories, { draft = f.copy(categories = it) }, most = 4) }
                    Labelled("สไตล์คลิป", help = "ไม่บังคับ", count = "${f.styles.size}/4") { ChipPicks(Labels.contentStyles, f.styles, { draft = f.copy(styles = it) }, most = 4) }
                }
                ProfileChannels(f.platforms) { draft = f.copy(platforms = it) }
                ProfileAudience(f, change)
                ProfileWork(f, change)
                ProfileContact(f, change)
            }
        }
    }
    AskDialog(
        hiding, { save.error = null; hiding = false }, "ซ่อนโปรไฟล์ชั่วคราว", "ซ่อนโปรไฟล์", { send(false) },
        text = "นายจ้างจะค้นไม่เจอโปรไฟล์และบริการของคุณจนกว่าจะเปิดอีกครั้ง ข้อมูลที่กรอกไว้ยังอยู่ครบ", cancel = "ยังก่อน", busy = save.busy,
    ) { save.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
}
