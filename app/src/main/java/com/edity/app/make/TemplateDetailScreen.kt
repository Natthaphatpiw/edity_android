package com.edity.app.make

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.core.generated.ClipTemplate
import com.edity.app.core.generated.TemplateSpec
import com.edity.app.core.media.Picked
import com.edity.app.core.media.pickMedia
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.LinkButton
import com.edity.app.design.NetImage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SampleTag
import com.edity.app.design.SectionHead
import com.edity.app.design.SideScroll
import com.edity.app.design.Skeleton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.Video
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.playUnasked
import com.edity.app.design.raiseShadow
import com.edity.app.design.rememberVideo
import com.edity.app.design.windowHeightDp
import com.edity.app.editor.openEditor
import com.edity.app.make.cut.at
import com.edity.app.make.cut.list
import com.edity.app.make.cut.quietly
import com.edity.app.make.cut.read
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.home.TemplateTile
import com.edity.app.make.home.onePerKind
import com.edity.app.make.templates.ShelfTemplate
import com.edity.app.make.templates.SlotList
import com.edity.app.make.templates.byEdity
import com.edity.app.make.templates.look
import com.edity.app.make.templates.openTemplate
import com.edity.app.make.templates.ratioOf
import com.edity.app.make.templates.sample
import com.edity.app.make.templates.shelfTemplate
import com.edity.app.make.templates.song
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.safety.RemovedNote
import com.edity.app.safety.Reportable
import com.edity.app.safety.SafetyMenu
import com.edity.app.safety.removed
import com.edity.app.shared.CallError
import com.edity.app.shared.ShareLink
import kotlinx.serialization.json.JsonElement

private class Detail(val shelf: ShelfTemplate, val related: List<ClipTemplate>)

/** One template: how it plays, what has to be filmed, what it costs, and the way into the editor */
@Composable
fun TemplateDetailScreen(route: MakeRoute.TemplateDetail) {
    val nav = LocalNav.current
    val page = resource("template", route.id) {
        Api.get<JsonElement>("/v1/templates/${route.id}").let { a -> Detail(a.at("template").shelfTemplate() ?: throw ApiException(404, "ไม่พบเทมเพลตนี้"), a.at("related").list.mapNotNull { it.read<ClipTemplate>() }) }
    }
    val use = action("use")
    val unlock = action("unlock")
    // back from the plans or the credits: what is locked may be open now
    var away by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (away) { away = false; page.reload() } }

    fun open(files: List<Picked>) {
        val t = page.data?.shelf?.template ?: return
        use.run {
            try {
                val spec = Api.post<JsonElement>("/v1/templates/${t.id}/use").at("spec").read<TemplateSpec>() ?: throw ApiException(502, "เปิดเทมเพลตนี้ไม่ได้ ลองอีกครั้ง")
                nav.openEditor(openTemplate(spec, t.title, files, t.id))
            } catch (e: ApiException) {
                if (e.status != 402) throw e
                page.reload()
                throw ApiException(402, "ปลดล็อกเทมเพลตนี้ก่อนจึงจะใช้ได้")
            }
        }
    }
    val slots = page.data?.shelf?.template?.slotCount?.toInt() ?: 1
    val pick = pickMedia(most = slots.coerceAtLeast(1)) { open(it) }

    Page(
        page.data?.shelf?.template?.title ?: "เทมเพลต",
        onRefresh = page::refresh,
        actions = page.data?.shelf?.template?.takeIf { it.status == "published" && !it.removed }?.let { t ->
            {
                ShareLink("/templates/${t.id}", t.title)
                if (!t.byEdity && t.author.id != Session.user?.id) SafetyMenu(Reportable("template", t.id, t.title), "รายงานเทมเพลตนี้", person = null)
            }
        },
        bottom = page.data?.shelf?.let { t ->
            {
                use.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
                CallError(unlock.error)
                when {
                    !t.locked -> PillButton(if (use.busy) "กำลังเตรียม Editor" else "เลือกคลิปใส่ ${t.template.slotCount.whole} ช่อง", pick, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = use.busy)
                    !sellsHere -> Text("เทมเพลตนี้ยังไม่เปิดให้ใช้ในแอป", Modifier.fillMaxWidth(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
                    Session.signedIn -> PillButton(if (unlock.busy) "กำลังปลดล็อก" else "ปลดล็อกด้วย ${t.cost} เครดิต", {
                        unlock.run {
                            try {
                                Api.post<Unit>("/v1/templates/${route.id}/unlock-credits")
                            } catch (e: ApiException) {
                                if (e.needsCredits) away = true
                                throw e
                            }
                            page.data = page.data?.let { Detail(it.shelf.with(owned = true), it.related) }
                            page.reload()
                            Changes.tell("templates")
                            quietly { Session.refresh() }
                        }
                    }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = unlock.busy)
                    else -> PillButton("เข้าสู่ระบบเพื่อปลดล็อก", { nav.withAccount("ปลดล็อกเทมเพลต") { } }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                }
            }
        },
    ) {
        loaded(page, skeleton = { DetailBones() }) { d ->
            val t = d.shelf.template
            if (t.removed) item(key = "removed") { RemovedNote("template") }
            item(key = "film") { Film(t) }
            if (t.description.isNotBlank()) item(key = "about") { Text(t.description, Modifier.padding(horizontal = 4.dp), color = Palette.N700) }
            item(key = "use") { UseCard(d.shelf, use.busy, { open(emptyList()) }, { away = true; nav.open(HubRoute.HubPlan) }) { new -> page.data = Detail(new, d.related) } }
            item(key = "slots") { EdityCard { CardHead("ช่องที่ต้องถ่าย"); SlotList(t.spec) } }
            val near = d.related.filter { sellsHere || it.price <= 0 }
            if (near.isNotEmpty()) item(key = "near") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHead("เทมเพลตใกล้เคียง")
                    SideScroll { items(onePerKind(near, 6), key = { it.id }) { r -> TemplateTile(r, Modifier.width(142.dp)) { nav.open(MakeRoute.TemplateDetail(r.id)) } } }
                }
            }
        }
    }
}

@Composable
private fun Film(t: ClipTemplate) {
    val shape = ratioOf(t.aspectRatio)
    val tall = (windowHeightDp * 0.52f).dp.coerceIn(220.dp, 460.dp)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.height(tall).aspectRatio(shape, matchHeightConstraintsFirst = true).raiseShadow(Corner.card)) {
            val film = t.previewVideo
            if (film.isNullOrEmpty()) NetImage(t.cover, Modifier.fillMaxSize(), shape = Corner.card, fill = Palette.N200)
            else {
                val video = rememberVideo(film)
                LaunchedEffect(video) { video.playUnasked() }
                Video(video, Modifier.fillMaxSize(), poster = t.cover, shape = Corner.card, crop = true, loop = true, muted = true)
            }
        }
    }
}

/** what it costs, what is in it, and the other way to use it */
@Composable
private fun UseCard(t: ShelfTemplate, busy: Boolean, onEmpty: () -> Unit, onPlans: () -> Unit, onSaved: (ShelfTemplate) -> Unit) = EdityCard {
    val nav = LocalNav.current
    val save = action("save")
    val c = t.template
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        NumberText(when { c.price <= 0 -> "ฟรี"; t.owned -> "ปลดล็อกแล้ว"; sellsHere -> "${t.cost} เครดิต"; else -> "พรีเมียม" }, Modifier.alignByBaseline(), style = Type.Xl2)
        if (c.price > 0 && (sellsHere || t.owned)) Text(if (t.owned) "ใช้ได้ไม่จำกัด" else "ปลดล็อกครั้งเดียว ใช้ได้ตลอด", Modifier.weight(1f).alignByBaseline(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.End)
    }
    if (!t.locked) {
        PillButton("เปิดใน Editor ก่อน ใส่คลิปทีหลัง", onEmpty, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.Line, size = ButtonSize.Large, enabled = !busy)
        Text("เลือกหลายไฟล์ได้ คลิปจะเรียงลงช่องตามลำดับ ช่องที่เหลือใส่ต่อใน Editor", Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.Ink2)
    } else if (sellsHere && Session.signedIn) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("หรือ", style = Type.Sm, color = Palette.Ink2)
        LinkButton("สมัคร Pro แล้วใช้ได้ทุกเทมเพลต", onPlans)
    }
    Column(Modifier.padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("โดย", Modifier.weight(1f), style = Type.Row, color = Palette.Ink2)
            Text(if (c.byEdity) "ทีม Edity" else "@${c.author.handle}", style = Type.Row.medium)
            if (c.sample) SampleTag()
        }
        PairRow("ความยาว", "${c.slotCount.whole} ช่อง ${c.duration.whole} วินาที")
        PairRow("สัดส่วน", if (c.aspectRatio == "3:4") "แนวตั้ง 3:4" else "แนวตั้ง 9:16")
        PairRow("เพลง", c.spec.song)
        PairRow("โทนสี", c.spec.look)
        PairRow("เสียงเอฟเฟกต์", "${c.spec.sfx.size} จุด")
    }
    if (c.tags.isNotEmpty()) Text(c.tags.joinToString("  ") { "#$it" }, Modifier.padding(top = 8.dp), style = Type.Sm, color = Palette.Ink2)
    if (Session.signedIn) PillButton(if (t.saved) "บันทึกไว้แล้ว" else "บันทึกไว้ดูทีหลัง", {
        save.run {
            onSaved(t.with(saved = !t.saved))
            try {
                Api.post<Unit>("/v1/templates/${c.id}/save")
                Changes.tell("templates", "my templates")
            } catch (e: ApiException) {
                onSaved(t)
                Toasts.show(e.message)
            }
        }
    }, Modifier.padding(top = 10.dp), kind = ButtonKind.Line, glyph = if (t.saved) Glyph.Check else Glyph.Plus)
}

@Composable
private fun DetailBones() = Column(verticalArrangement = Arrangement.spacedBy(Space.cards), horizontalAlignment = Alignment.CenterHorizontally) {
    Skeleton(Modifier.height(380.dp).aspectRatio(9f / 16, matchHeightConstraintsFirst = true), Corner.card)
    EdityCard { SkeletonRows(4) }
}
