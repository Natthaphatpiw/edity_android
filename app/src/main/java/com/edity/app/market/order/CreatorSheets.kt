package com.edity.app.market.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.fileSize
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.UploadStatus
import com.edity.app.core.media.Picked
import com.edity.app.core.media.pickFiles
import com.edity.app.core.media.pickMedia
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.UploadFor
import com.edity.app.core.upload.Uploads
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CheckRow
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityTextField
import com.edity.app.design.LinkButton
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.market.Folded
import com.edity.app.market.LinkField
import com.edity.app.market.NumberedLines
import com.edity.app.market.WrittenBrief
import com.edity.app.market.adRights
import com.edity.app.market.brief
import com.edity.app.market.isSecureLink
import com.edity.app.market.pasted
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute

@Composable
internal fun PostSheet(desk: OrderDesk, o: Order) {
    var link by rememberSaveable { mutableStateOf("") }
    StepSheet(
        desk, OrderSheet.Post, "ส่งลิงก์โพสต์", "ลงตามร่างที่อนุมัติ แล้ววางลิงก์โพสต์ที่นี่" + if ((o.sparkAdsDays ?: 0.0) > 0) " ขั้นต่อไปคือส่งรหัสโฆษณาให้แบรนด์" else "",
        "ส่งลิงก์โพสต์", link.isSecureLink, { desk.act("submit_post", "link" to link.trim()) },
    ) { LinkField("ลิงก์โพสต์", link, { link = it }) }
}

@Composable
internal fun SparkSheet(desk: OrderDesk, o: Order) {
    val context = LocalContext.current
    var code by rememberSaveable(o.sparkCode) { mutableStateOf(o.sparkCode.orEmpty()) }
    StepSheet(
        desk, OrderSheet.Spark, "รหัสโฆษณาจาก TikTok", adRights(o.sparkAdsDays),
        if (o.missesSpark) Labels.actionLabel["submit_spark_code"].orEmpty() else "เปลี่ยนรหัส", code.isNotBlank() && code.trim() != o.sparkCode, { desk.act("submit_spark_code", "sparkCode" to code.trim()) },
    ) {
        NumberedLines(
            listOf(
                "เปิดคลิปที่โพสต์แล้วในแอป TikTok แล้วแตะจุดสามจุด",
                "เลือก “การตั้งค่าโฆษณา” (Ad settings) แล้วเปิด “อนุญาตให้ใช้เป็นโฆษณา” (Ad authorization)",
                "กด “สร้างรหัส” (Generate) เลือกเวลาที่ใกล้ ${(o.sparkAdsDays ?: 0.0).whole} วันตามที่ตกลงที่สุด",
                "คัดลอกรหัสมาวางที่นี่",
            ),
            style = Type.Base,
        )
        EdityTextField(code, { code = it }, label = "รหัสโฆษณา", keyboard = KeyboardType.Ascii, ime = ImeAction.Done, maxLength = 160, trailing = { LinkButton("วาง", { context.pasted()?.let { code = it.take(160) } }) })
    }
}

/** what keeps a round of changes from happening: each line is a common reason for a redo */
private fun draftChecks(d: OrderView): List<String> {
    val b = d.brief?.written ?: WrittenBrief(null)
    return listOfNotNull(
        if (b.bannedClaims.isEmpty()) "ไม่มีคำอ้างเกินจริง เช่น เห็นผลทันที หายขาด" else "ไม่มีคำที่แบรนด์ห้าม: ${b.bannedClaims.joinToString(", ")}",
        if (b.mustShow.isEmpty()) "เห็นสินค้าชัด ไม่หลุดโฟกัส" else "เห็นในคลิปแล้ว: ${b.mustShow}",
        if (b.seconds > 0) "ความยาวประมาณ ${b.seconds} วินาที" else "ความยาวและจำนวนคลิปตรงกับที่ตกลง",
        if (d.brief?.threeHooks == true) "มีช่วงเปิดคลิปครบ 3 แบบ" else null,
        if ((d.order.sparkAdsDays ?: 0.0) > 0) "เพลง ภาพ และคลิปที่ใช้ เอาไปยิงแอดได้" else "เพลง ภาพ และคลิปที่ใช้ มีสิทธิ์ใช้จริง",
    )
}

/** Sending a draft: the checks first, then a clip from the library into the review room, or a link or a file instead */
@Composable
internal fun DraftSheet(desk: OrderDesk, d: OrderView) {
    val nav = LocalNav.current
    val checks = draftChecks(d)
    var done by rememberSaveable(d.order.revisionsUsed) { mutableStateOf(listOf<String>()) }
    val ready = checks.all { it in done }
    BottomSheet(
        desk.sheet == OrderSheet.Draft, desk::close, if (d.order.status == "revision_requested") "แก้ร่าง แล้วส่งใหม่" else "ส่งร่างให้แบรนด์ตรวจ", "ส่งให้ตรวจก่อน อย่าเพิ่งลงโพสต์จริง",
        bottom = {
            PillButton("เลือกคลิปส่งให้ตรวจ", { desk.open(OrderSheet.Clip) }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = ready)
            Text(if (ready) "แบรนด์จะปักความเห็นบนคลิปได้เลย" else "ติ๊กให้ครบก่อน ปุ่มส่งจะเปิด", Modifier.fillMaxWidth(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
        },
    ) {
        PillButton("เปิดตัดคลิปสำหรับงานนี้ใน Edity", { desk.close(); nav.open(MakeRoute.Studio(orderId = d.order.id)) }, kind = ButtonKind.Line)
        Text("ก่อนส่ง เช็กให้ครบ", Modifier.padding(top = 18.dp, bottom = 4.dp), style = Type.Base.semibold)
        checks.forEach { c -> CheckRow(c, c in done, { done = if (it) done + c else done - c }) }
        Folded("ส่งเป็นลิงก์หรือแนบไฟล์แทน", Modifier.padding(top = 8.dp, bottom = 8.dp)) { OtherDraft(desk, d.order, ready) }
    }
}

@Composable
private fun ColumnScope.OtherDraft(desk: OrderDesk, o: Order, ready: Boolean) {
    var link by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var attached by rememberSaveable { mutableStateOf<String?>(null) }
    var part by remember { mutableStateOf<Float?>(null) }
    val store = resource("uploads status") { Api.get<UploadStatus>("/v1/uploads/status") }.data
    val send = action("attach draft")
    val limit = store?.takeIf { it.ready }?.maxBytes ?: 0.0
    fun attach(f: Picked) = send.run {
        if (f.size > limit) throw ApiException(400, "ไฟล์ใหญ่เกิน ${fileSize(limit)} ส่งเป็นลิงก์แทนได้")
        part = 0f
        attached = null
        try {
            link = Uploads.send(f, UploadFor.Order(o.id)) { part = it }
            attached = f.name
        } finally {
            part = null
        }
    }
    val gallery = pickMedia { it.firstOrNull()?.let(::attach) }
    val files = pickFiles("video/*", "image/*") { it.firstOrNull()?.let(::attach) }
    var choosing by remember { mutableStateOf(false) }
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LinkField("ลิงก์ร่างคลิป", link, { link = it; attached = null }, help = "เช่น Google Drive ที่เปิดดูได้ทุกคนที่มีลิงก์")
        val now = part
        if (now != null) ProgressBar(now, label = "กำลังอัปโหลด")
        else if (limit > 0) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box {
                PillButton("แนบไฟล์คลิป", { choosing = true }, kind = ButtonKind.Line, icon = DuoIcon.Upload)
                Menu(choosing, { choosing = false }, listOf(MenuItem("คลังรูปภาพ", DuoIcon.Image) { gallery() }, MenuItem("ไฟล์ในเครื่อง", DuoIcon.Folder) { files() }))
            }
            Text(attached?.let { "แนบ $it แล้ว" } ?: "วิดีโอหรือรูป ไม่เกิน ${fileSize(limit)}", style = Type.Sm, color = Palette.Ink2)
        }
        send.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        EdityTextField(note, { note = it }, label = "ข้อความถึงแบรนด์ (ไม่บังคับ)", maxLength = 300, ime = ImeAction.Done)
        if (desk.sheet == OrderSheet.Draft) desk.press.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        PillButton(
            Labels.actionLabel["submit_draft"].orEmpty(), { desk.press.run { desk.act("submit_draft", "link" to link.trim(), "note" to note.trim().ifEmpty { null }) } },
            Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, enabled = ready && part == null && link.isSecureLink, busy = desk.press.busy,
        )
    }
}
