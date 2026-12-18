package com.edity.app.hub.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.media.jpeg
import com.edity.app.core.media.shareText
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.action
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Copied
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.rememberCopied
import com.edity.app.hub.planner.open
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.QrPicture
import com.edity.app.shared.keepInGallery
import com.edity.app.shared.qrBitmap
import com.edity.app.shared.shareFile
import com.edity.app.shared.siteLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** where the page lives: copy it, send it, open it, show its QR. [hidden]: only its owner can open it while the profile is a draft */
@Composable
internal fun KitLinkCard(handle: String, hidden: Boolean) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val address = siteLink("/m/$handle")
    var qr by rememberSaveable { mutableStateOf(false) }
    val copied = rememberCopied()
    SkyCard {
        CardHead("ลิงก์ของคุณ", sub = "แปะไว้ในโปรไฟล์ TikTok หรือส่งให้แบรนด์ได้ทันที")
        Row(
            Modifier.padding(vertical = 14.dp).fillMaxWidth().background(Palette.Card, Corner.field).press(Corner.field, label = "คัดลอกลิงก์") { copied.copy(address) }.heightIn(min = 52.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(address.substringAfter("://"), Modifier.weight(1f), style = Type.Base.medium, maxLines = 1)
            if (copied.now) Text(Copied.SAID, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = Type.Sm, color = Palette.Ink2)
            Icon(if (copied.now) Glyph.Check else Glyph.Copy, size = 18.dp, tint = if (copied.now) Palette.Ink else Palette.Ink2, weight = if (copied.now) 2.6f else 2f)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("ส่งลิงก์", { context.shareText(address) }, glyph = Glyph.Share)
            PillButton("เปิดหน้าจริง", { nav.open(MarketRoute.MediaKit(handle)) }, kind = ButtonKind.Line)
            PillButton("QR", { qr = true }, Modifier.semantics { contentDescription = "แสดง QR ของลิงก์" }, kind = ButtonKind.Line)
        }
        if (hidden) Notice("ตอนนี้มีแค่คุณที่เปิดลิงก์นี้ได้ เปิดโปรไฟล์ก่อน แล้วคนอื่นจะเห็น", Modifier.padding(top = 14.dp), NoticeTone.Warn, "ไปเปิดโปรไฟล์") { nav.open(HubRoute.HubProfile) }
    }
    KitQr(qr, address, handle) { qr = false }
}

/** the link as a QR, to show at a meeting or put in a slide */
@Composable
private fun KitQr(open: Boolean, address: String, handle: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val save = action("save qr")
    BottomSheet(
        open, onClose, "QR ของมีเดียคิท", help = address.substringAfter("://"),
        bottom = {
            CallError(save.error)
            PillButton("บันทึกรูป QR", {
                save.run {
                    val picture = withContext(Dispatchers.Default) { qrBitmap(address, 1200)?.jpeg(95) } ?: throw ApiException(400, "บันทึกรูปไม่สำเร็จ ลองใหม่อีกครั้ง")
                    context.keepInGallery(shareFile("Edity QR $handle.jpg").apply { writeBytes(picture) }, "image/jpeg")
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy)
        },
    ) {
        Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
            QrPicture(address, Modifier.widthIn(max = 260.dp).fillMaxWidth().aspectRatio(1f), label = "QR ไปที่ $address")
        }
    }
}
