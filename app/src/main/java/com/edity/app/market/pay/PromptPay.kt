package com.edity.app.market.pay

import androidx.core.graphics.createBitmap
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas // keep
import android.graphics.Paint
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.edity.app.R
import com.edity.app.core.format.baht
import com.edity.app.core.format.clock
import com.edity.app.core.format.dateTime
import com.edity.app.core.generated.PaymentOrder
import com.edity.app.core.media.pickMedia
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.FormPage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.market.NumberedLines
import com.edity.app.shared.QrPicture
import com.edity.app.shared.keepInGallery
import com.edity.app.shared.qrBitmap
import com.edity.app.shared.shareFile
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** The QR with its amount and the time it stays good, saving it for the bank app on this same phone, and the slip */
@Composable
internal fun PromptPay(desk: PayDesk, p: PaymentOrder, taxInvoice: Boolean, onOther: (() -> Unit)?) {
    val context = LocalContext.current
    var saved by rememberSaveable(p.id) { mutableStateOf(false) }
    val keep = action("keep qr")
    val now by produceState(Instant.now()) { while (true) { value = Instant.now(); delay(1_000) } }
    val left = dateTime(p.expiresAt)?.let { Duration.between(now, it.toInstant()).seconds }
    val late = p.qrPayload.isEmpty() || left != null && left <= 0
    val slip = pickMedia(ActivityResultContracts.PickVisualMedia.ImageOnly) { it.firstOrNull()?.let(desk::send) }
    fun save() = keep.run {
        val file = shareFile("edity-qr-${p.id.takeLast(6)}.png")
        withContext(Dispatchers.IO) { file.outputStream().use { qrCard(context, p).compress(Bitmap.CompressFormat.PNG, 100, it) } }
        context.keepInGallery(file, "image/png")
        saved = true
    }

    FormPage(
        payTitle(desk.kind), sub = p.label,
        bottom = {
            (desk.sending.error ?: keep.error ?: desk.opening.error)?.let { Notice(it.message, tone = NoticeTone.Bad) }
            if (desk.sending.busy) Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                Spinner(size = 20.dp)
                Text("กำลังตรวจสลิป", style = Type.Base.medium)
            } else {
                // the QR is saved first: the bank app is on this same phone
                val first = late || saved
                if (first) PillButton("แนบสลิป", slip, Modifier.fillMaxWidth(), size = ButtonSize.Large) else PillButton("บันทึกรูป QR", { save() }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = keep.busy)
                when {
                    late -> PillButton("สร้าง QR ใหม่", { desk.open() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, busy = desk.opening.busy)
                    saved -> PillButton("บันทึกรูป QR อีกครั้ง", { save() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, busy = keep.busy)
                    else -> PillButton("แนบสลิป", slip, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
                }
            }
        },
    ) {
        if (p.status == "rejected") Notice("สลิปก่อนหน้านี้ใช้ไม่ได้" + p.note?.takeIf { it.isNotEmpty() }?.let { ": $it" }.orEmpty(), tone = NoticeTone.Bad)
        EdityCard {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.Bottom) {
                NumberText(baht(p.amountThb), style = Type.Xl3)
                if (!late && left != null) NumberText("ใช้ได้อีก ${clock(left.toDouble())}", Modifier.padding(bottom = 6.dp), style = Type.Sm.medium, color = Palette.Ink2)
            }
            if (late) Notice(if (p.status == "rejected") "แนบสลิปใบใหม่ หรือสร้าง QR ใหม่ถ้ายังไม่ได้โอน" else "QR หมดเวลาแล้ว ถ้าโอนไปแล้วแนบสลิปได้เลย ถ้ายังไม่โอนให้สร้าง QR ใหม่", Modifier.padding(top = 10.dp), NoticeTone.Warn)
            else {
                Box(Modifier.padding(vertical = 16.dp).align(Alignment.CenterHorizontally).background(Palette.Card, Corner.inner).border(1.5.dp, Palette.N200, Corner.inner).padding(16.dp)) {
                    QrPicture(p.qrPayload, Modifier.size(220.dp), "คิวอาร์พร้อมเพย์ ${baht(p.amountThb)}")
                }
                NumberedLines(listOf("บันทึกรูป QR แล้วเปิดในแอปธนาคาร ยอดเงินขึ้นให้เอง", "เช็กชื่อผู้รับให้ตรงกับ ${p.accountName}", "กลับมาแนบสลิปที่นี่"), style = Type.Base)
            }
        }
        Text(
            (if (p.mode == "auto") "ตรวจกับธนาคารอัตโนมัติ ได้รับทันทีที่สลิปถูกต้อง" else "ทีมงานตรวจสลิปก่อน แล้วระบบเพิ่มให้เอง") + " จ่ายครั้งเดียว ไม่ตัดเงินอัตโนมัติ" + if (taxInvoice) " ขอใบกำกับภาษีได้หลังชำระเงิน" else "",
            Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.Ink2,
        )
        if (onOther != null) PillButton("เลือกแพ็กอื่น", onOther, Modifier.align(Alignment.CenterHorizontally), kind = ButtonKind.Quiet, enabled = !desk.sending.busy)
    }
}

/** the QR with the amount and the receiver under it, for the bank app to read from the gallery */
private fun qrCard(context: Context, p: PaymentOrder): Bitmap {
    val side = 1024
    val qr = qrBitmap(p.qrPayload, side) ?: throw ApiException(400, "บันทึกรูปไม่สำเร็จ ลองใหม่อีกครั้ง")
    val card = createBitmap(side, side + side / 5)
    val canvas = Canvas(card)
    canvas.drawColor(Palette.Card.toArgb())
    canvas.drawBitmap(qr, 0f, 0f, null)
    fun line(text: String, font: Int, part: Float, below: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Palette.Ink.toArgb(); textAlign = Paint.Align.CENTER; textSize = side * part; typeface = ResourcesCompat.getFont(context, font) }
        canvas.drawText(text, side / 2f, side * below, paint)
    }
    line(baht(p.amountThb), R.font.notosansthai_semibold, 0.07f, 1.04f)
    line(p.accountName, R.font.notosansthai_regular, 0.045f, 1.12f)
    return card
}
