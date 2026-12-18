package com.edity.app.make

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CreatorMemory
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.generated.StylePack
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Action
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.core.state.resource
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipFlow
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.EmptyState
import com.edity.app.design.FormPage
import com.edity.app.design.LinkButton
import com.edity.app.design.Loaded
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Skeleton
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.make.cut.plainWords
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.styles.ClipStrip
import com.edity.app.make.styles.MyPacks
import com.edity.app.make.styles.PACK_SHARE
import com.edity.app.make.styles.PackPrice
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.NumberField
import com.edity.app.shared.askBeforeLeaving
import kotlinx.coroutines.flow.first

/** Puts one of the person's own styles up for others, or changes one that is up */
@Composable
fun StyleShareScreen(route: MakeRoute.StyleShare) {
    val mine = if (route.packId == null) null else resource("my-packs", on = "packs") { Api.get<MyPacks>("/v1/style-packs/mine") }
    val pack = mine?.data?.made?.firstOrNull { it.id == route.packId }
    if (mine == null || pack != null) return PackForm(pack)
    Page(if (sellsHere) "แบ่งปันหรือขายสไตล์" else "แบ่งปันสไตล์") {
        loaded(mine) { item { EdityCard { EmptyState("ไม่พบสไตล์นี้", icon = DuoIcon.Filter) } } }
    }
}

@Composable
private fun PackForm(pack: StylePack?) {
    val nav = LocalNav.current
    val memory = if (pack == null) resource("memory", on = "memory") { Api.get<CreatorMemory>("/v1/me/memory") } else null
    val clips = pages("clips", key = CreatorVideo::id, on = "videos") { page<CreatorVideo>(it, "/v1/hub/videos") }
    val send = action("send")
    val drop = action("drop")
    var style by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf(pack?.title.orEmpty()) }
    var about by rememberSaveable { mutableStateOf(pack?.description.orEmpty()) }
    var price by rememberSaveable { mutableDoubleStateOf(pack?.price ?: 0.0) }
    var after by rememberSaveable { mutableStateOf(pack?.sampleAfter.orEmpty()) }
    var before by rememberSaveable { mutableStateOf(pack?.sampleBefore.orEmpty()) }
    var live by rememberSaveable { mutableStateOf(pack == null || pack.status == "published") }
    var leaving by rememberSaveable { mutableStateOf(false) }

    val badPrice = price > 0 && price !in PackPrice
    val ready = (pack != null || style.isNotEmpty()) && title.trim().length >= 3 && !badPrice && (price == 0.0 || after.isNotEmpty())
    val changed = if (pack == null) style.isNotEmpty() || title.isNotEmpty() || about.isNotEmpty()
    else pack.title != title || pack.description != about || pack.price != price || pack.sampleAfter.orEmpty() != after || pack.sampleBefore.orEmpty() != before || (pack.status == "published") != live
    val back = askBeforeLeaving(changed && !send.busy && !drop.busy)
    val range = "${PackPrice.start.whole} ถึง ${PackPrice.endInclusive.whole} บาท"

    FormPage(
        if (pack != null) "แก้ไขสไตล์ที่แบ่งปัน" else if (sellsHere) "แบ่งปันหรือขายสไตล์" else "แบ่งปันสไตล์",
        onBack = back,
        bottom = {
            CallError(send.error)
            PillButton(if (send.busy) "กำลังบันทึก" else if (pack != null) "บันทึก" else "เผยแพร่", {
                send.run {
                    val body = json(
                        "title" to title.trim(), "description" to about.trim(), "price" to price, "sampleAfter" to after, "sampleBefore" to if (after.isEmpty()) "" else before,
                        "publish" to live, "styleProfileId" to style.ifEmpty { null },
                    )
                    if (pack == null) Api.post<Unit>("/v1/style-packs", body) else Api.patch<Unit>("/v1/style-packs/${pack.id}", body)
                    Toasts.show(if (pack == null) "เผยแพร่แล้ว" else "บันทึกแล้ว")
                    Changes.tell("packs")
                    nav.back()
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = ready, busy = send.busy)
        },
    ) {
        if (memory != null) EdityCard {
            Text("สไตล์ไหน", Modifier.padding(bottom = 10.dp), style = Type.Sm.medium)
            Loaded(memory, skeleton = { Skeleton(Modifier.fillMaxWidth().height(44.dp), Corner.pill) }) { m ->
                // a style that came from someone else is not theirs to pass on
                val own = m.styles.filter { it.packId.isNullOrEmpty() }
                if (own.isEmpty()) {
                    Text("ยังไม่มีสไตล์ของตัวเอง", style = Type.Sm, color = Palette.Ink2)
                    LinkButton("ให้ Edity เรียนจากคลิปของคุณก่อน", { nav.open(MakeRoute.Studio(reference = true)) }, Modifier.heightIn(min = 48.dp))
                } else ChipFlow(own.map { it.id to it.name }, { it == style }, { id ->
                    style = id
                    val s = own.first { it.id == id }
                    if (title.isEmpty()) title = s.name.take(60)
                    if (about.isEmpty()) about = plainWords(s.dna.summary).take(400)
                })
            }
        }
        EdityCard {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                EdityTextField(title, { title = it }, label = "ชื่อ", placeholder = "เช่น รีวิวน้ำหอม ตัดช้า โทนอุ่น", maxLength = 60)
                TextArea(about, { about = it }, label = "คลิปที่ได้เป็นแบบไหน (ไม่บังคับ)", minLines = 2, maxLines = 6, maxLength = 400)
                if (sellsHere) NumberField("ราคา", price, { price = it }, suffix = "บาท", help = "0 คือแจกฟรี หรือ $range คุณได้รับ $PACK_SHARE%", error = if (badPrice) "ราคาต้องเป็น 0 หรือ $range" else null, max = 9999.0)
            }
        }
        EdityCard {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                ClipStrip("คลิปตัวอย่างที่ตัดด้วยสไตล์นี้", if (price > 0) "จำเป็นเมื่อตั้งราคา คนซื้อดูจากคลิปนี้" else null, clips, after) { after = it }
                if (after.isNotEmpty()) ClipStrip("คลิปก่อนตัด", "ไม่บังคับ ใส่แล้วคนเห็นความต่างชัดขึ้น", clips, before) { before = it }
            }
        }
        if (pack != null) {
            EdityCard { SwitchRow("แสดงให้คนอื่นเห็น", live, { live = it }) }
            PillButton(if (pack.sales > 0) "หยุดแจกหรือขาย" else "ลบ", { leaving = true }, Modifier.fillMaxWidth(), kind = ButtonKind.Danger, size = ButtonSize.Large)
        }
    }
    if (pack != null) DropPack(pack, leaving, { leaving = false }, drop)
}

/** takes one's own style off the shelf for good; whoever has it keeps it */
@Composable
internal fun DropPack(pack: StylePack, open: Boolean, onClose: () -> Unit, drop: Action) {
    val nav = LocalNav.current
    val sold = pack.sales > 0
    AskDialog(
        open, { onClose(); drop.error = null }, if (sold) "หยุดแจกหรือขาย ${pack.title}?" else "ลบ ${pack.title}?", if (sold) "หยุดแจกหรือขาย" else "ลบ",
        {
            drop.run {
                Api.delete<Unit>("/v1/style-packs/${pack.id}")
                Toasts.show(if (sold) "หยุดแจกหรือขายแล้ว" else "ลบแล้ว")
                Changes.tell("packs")
                nav.back()
            }
        },
        text = if (sold) "คนที่มีสไตล์นี้แล้วยังใช้ต่อได้" else null, kind = ButtonKind.Delete, cancel = "ไม่ใช่ตอนนี้", busy = drop.busy,
    ) { CallError(drop.error) }
}
