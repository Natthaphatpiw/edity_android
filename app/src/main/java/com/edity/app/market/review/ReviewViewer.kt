package com.edity.app.market.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.edity.app.core.Hosts
import com.edity.app.core.generated.ReviewLink
import com.edity.app.core.generated.ReviewRoomData
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Http
import com.edity.app.core.net.await
import com.edity.app.core.session.Session
import com.edity.app.core.state.retain
import com.edity.app.core.upload.address
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.CheckRow
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Icon
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.market.Folded
import com.edity.app.market.LongWork
import com.edity.app.market.WorkProgress
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.keepInGallery
import com.edity.app.shared.share
import com.edity.app.shared.shareFile
import okhttp3.Request
import java.io.File
import java.io.IOException

private val Points5 = listOf("เห็นสินค้าชัดและถูกตัว", "ชื่อแบรนด์ ราคา และโปรโมชันถูกต้อง", "ไม่มีคำกล่าวอ้างเกินจริง", "ซับไม่มีคำผิดและไม่บังสินค้า", "ช่วง 3 วินาทีแรกชวนดูต่อ")

private val ReviewLink.approver get() = approvedBy?.ifEmpty { null } ?: "ลูกค้า"

/** The client's side: where the draft stands, what to look for, and the real file once it is theirs */
@Composable
internal fun ReviewViewerCard(room: ReviewRoomData, review: ReviewLink) {
    val nav = LocalNav.current
    val o = room.order
    val file = room.downloadUrl
    EdityCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (review.released && file != null) {
                Passed("งานผ่านแล้ว ใช้ไฟล์จริงได้เลย")
                CleanFile(review.title, file)
                if (o != null && room.role == "buyer") PillButton("ไปขั้นต่อไปของงาน", { nav.open(MarketRoute.OrderRoom(o.id)) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
                if (o == null) HireAgain(room)
            } else if (review.approvedAt != null) {
                Passed("${review.approver} อนุมัติแล้ว")
                Text("รอ ${room.ownerName} ปล่อยไฟล์จริง ลิงก์นี้จะมีปุ่มดาวน์โหลดขึ้นมาเอง", style = Type.Sm, color = Palette.Ink2)
                HireAgain(room)
            } else if (o != null && room.role != "buyer") {
                Text("งานนี้ผู้จ้างเป็นคนอนุมัติ คุณดูคลิปและปักคอมเมนต์ช่วยได้")
                if (!Session.signedIn) PillButton("ฉันคือผู้จ้าง เข้าสู่ระบบ", { nav.withAccount("อนุมัติคลิปนี้") {} }, kind = ButtonKind.Line)
            } else if (o != null && o.status != "draft_submitted") {
                // past this step (paid out, disputed): the order has the rest
                val changing = o.status == "revision_requested"
                CardHead(if (changing) "ส่งให้ครีเอเตอร์แก้แล้ว" else "งานนี้ผ่านขั้นตรวจร่างแล้ว", sub = if (changing) "แก้เสร็จแล้วเวอร์ชันใหม่จะมาอยู่ในลิงก์นี้" else "ดูขั้นต่อไปในหน้างาน")
                PillButton("เปิดหน้างาน", { nav.open(MarketRoute.OrderRoom(o.id)) }, kind = ButtonKind.Line)
            } else {
                CardHead(if (review.changesRequestedAt != null) "ส่งให้แก้แล้ว รอเวอร์ชันใหม่" else "ดูจบแล้ว เป็นอย่างไรบ้าง")
                var ticked by rememberSaveable { mutableStateOf(listOf<Int>()) }
                Folded("5 ข้อที่ควรเช็กก่อนอนุมัติ") { Points5.forEachIndexed { i, p -> CheckRow(p, i in ticked, { ticked = if (it) ticked + i else ticked - i }) } }
            }
        }
    }
}

/** the clip passed: said once, in green */
@Composable
private fun Passed(text: String) = Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
    Icon(Glyph.Check, size = 24.dp, tint = Palette.Good, weight = 3f)
    Heading(text, Modifier.weight(1f))
}

/** a draft sent without an order: how to hire this creator through Edity next time */
@Composable
private fun HireAgain(room: ReviewRoomData) {
    val nav = LocalNav.current
    val handle = room.ownerHandle?.ifEmpty { null } ?: return
    Column {
        Hairline()
        ListRow("อยากจ้าง ${room.ownerName} อีก", sub = "ดูเรตและขอใบเสนอราคา", onClick = { nav.open(MarketRoute.MediaKit(handle)) })
    }
}

/** the file without a watermark, into the gallery or on to another app */
@Composable
private fun CleanFile(title: String, address: String) {
    val context = LocalContext.current
    val work = retain("clean file") { LongWork(it) }
    if (work.busy) return WorkProgress(work)
    work.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
    fun get(then: suspend (File) -> Unit) = work.run("กำลังโหลดไฟล์จริง") { step -> then(download(address, title, step)) }
    PillButton("บันทึกไฟล์จริงลงแกลเลอรี", { get { context.keepInGallery(it, "video/mp4") } }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
    PillButton("แชร์ไฟล์จริง", { get { context.share(it, "video/mp4", title) } }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
}

private suspend fun download(address: String, title: String, onProgress: (Float) -> Unit): File {
    val url = Hosts.absolute(address)
    val kind = url.toUri().lastPathSegment.orEmpty().substringAfterLast('.', "mp4").lowercase().takeIf { it in listOf("mp4", "mov", "webm", "m4v") } ?: "mp4"
    val file = shareFile("$title.$kind")
    val failed = ApiException(0, "โหลดไฟล์ไม่สำเร็จ ตรวจอินเทอร์เน็ตแล้วลองอีกครั้ง")
    try {
        Http.client.newCall(Request.Builder().url(url).build()).await { r ->
            val body = r.body
            if (!r.isSuccessful || body == null) throw IOException("${r.code}")
            val total = body.contentLength().coerceAtLeast(1).toFloat()
            var done = 0L
            val room = ByteArray(1 shl 16)
            file.outputStream().use { out ->
                val from = body.byteStream()
                while (true) {
                    val n = from.read(room)
                    if (n < 0) break
                    out.write(room, 0, n)
                    done += n
                    onProgress((done / total).coerceAtMost(1f))
                }
            }
        }
    } catch (_: IOException) {
        file.delete()
        throw failed
    }
    return file
}
