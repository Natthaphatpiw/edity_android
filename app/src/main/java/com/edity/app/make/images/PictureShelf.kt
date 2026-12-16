package com.edity.app.make.images

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.ApiException
import com.edity.app.core.upload.text
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Fill
import com.edity.app.design.Ground
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.LinkButton
import com.edity.app.design.LocalGround
import com.edity.app.design.NetImage
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Tick
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.make.studio.line
import com.edity.app.shared.copyText
import com.edity.app.shared.keepInGallery
import com.edity.app.shared.share
import com.edity.app.shared.shareFile
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The picture that is looked at, what can be done with it, and all the others. At most [room] go into a clip */
@Composable
internal fun PictureShelf(room: Int, onUse: () -> Unit) = EdityCard {
    val desk = ImageDesk
    val p = desk.picture ?: return@EdityCard EmptyState("ยังไม่มีภาพ", text = "พิมพ์บอกภาพที่อยากได้แล้วกดวาดภาพ หรือเลือกรูปสินค้ามาแต่ง ภาพที่ได้จะเก็บไว้ในเครื่องนี้ กลับมาเปิดใหม่ก็ยังอยู่", icon = DuoIcon.Image)
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Heading("ภาพของคุณ", Modifier.alignByBaseline())
                NumberText("${desk.all.size}", Modifier.alignByBaseline(), style = Type.Xl, color = Palette.Ink2)
            }
            Text(
                when (p.maker) { "upload" -> "รูปที่เลือกจากเครื่อง"; "library" -> "จากคลังภาพฟรี"; else -> "${Labels.imageStudioStyles[p.style].orEmpty()} สัดส่วน ${p.aspect} จาก ${ImageWords.makers[p.maker].orEmpty()}" },
                style = Type.Sm, color = Palette.Ink2,
            )
        }
        Large(p)
        Words(p)
        Doings(p)
        if (desk.all.size > 1) Others(p)
        val named = desk.all.filter { it.maker == "library" && (it.id in desk.picked || it.id == p.id) }.mapNotNull { it.credit?.line }.distinct().sorted()
        if (named.isNotEmpty()) Credits(named)
        val n = desk.picked.size.coerceAtLeast(1).coerceAtMost(room)
        Column(Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.inner).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NumberText("เลือกไว้ $n รูป ส่งไปใช้ในคลิปได้ครั้งละไม่เกิน $room รูป", style = Type.Sm)
            CompositionLocalProvider(LocalGround provides Ground.Desk) { PillButton(if (desk.picked.size < 2) "ใช้รูปนี้ในคลิป" else "นำไปตัดคลิป", onUse, kind = ButtonKind.Line) }
        }
    }
}

@Composable
private fun Large(p: ShelfPicture) {
    val ratio = if (p.height > 0) (p.width.toFloat() / p.height).coerceAtLeast(0.5f) else 1f
    val tall = (LocalConfiguration.current.screenHeightDp * 0.5f).dp.coerceIn(220.dp, 440.dp)
    BoxWithConstraints(Modifier.fillMaxWidth().clip(Corner.inner).then(if (p.transparent) Modifier.squares() else Modifier.background(Palette.N100)).padding(12.dp), contentAlignment = Alignment.Center) {
        val height = tall.coerceAtMost(maxWidth / ratio)
        NetImage(Uri.fromFile(p.path).toString(), Modifier.size(height * ratio, height), description = p.prompt, shape = Corner.tile, scale = ContentScale.Fit, fill = Color.Transparent)
    }
}

/** what stands behind a picture without a background */
private fun Modifier.squares() = drawBehind {
    drawRect(Palette.Card)
    val d = 9.dp.toPx()
    for (y in 0..(size.height / d).toInt()) for (x in 0..(size.width / d).toInt()) if ((x + y) % 2 == 0) drawRect(Palette.N100, Offset(x * d, y * d), Size(d, d))
}

@Composable
private fun Words(p: ShelfPicture) {
    var told by rememberSaveable(p.id) { mutableStateOf(false) }
    val enhanced = p.enhanced?.takeIf { it != p.prompt && p.editedFrom == null }
    Column {
        val of = when { p.editedFrom != null -> "แก้ตามคำสั่ง"; p.maker == "upload" -> "ไฟล์"; p.maker == "library" -> "คำค้น"; else -> "คำสั่ง" }
        Text("$of: ${p.prompt}", style = Type.Sm, color = Palette.Ink2, maxLines = if (told) Int.MAX_VALUE else 2)
        if (enhanced != null) {
            LinkButton(if (told) "ซ่อนคำที่ส่งให้ AI วาดจริง" else "ดูคำที่ส่งให้ AI วาดจริง", { told = !told }, Modifier.heightIn(min = 48.dp))
            if (told) Fill { SelectionContainer { Text(enhanced, style = Type.Sm, color = Palette.Ink2) } }
        }
    }
}

@Composable
private fun Doings(p: ShelfPicture) {
    val desk = ImageDesk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dropping by remember { mutableStateOf(false) }
    val name = "${p.prompt.take(40).ifBlank { "edity" }}.${p.path.extension}"
    fun send(then: suspend (File) -> Unit) { scope.launch { try { then(withContext(Dispatchers.IO) { p.path.copyTo(shareFile(name), overwrite = true) }) } catch (e: ApiException) { Toasts.show(e.message) } } }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PillButton("บันทึกลงเครื่อง", { send { context.keepInGallery(it, p.type) } }, kind = ButtonKind.Line)
        if (desk.work != ImageDesk.Work.Edit) PillButton("แก้ภาพนี้", desk::changeShown, kind = ButtonKind.Line)
        if (p.drawn && p.editedFrom == null) PillButton("ใช้คำสั่งนี้อีกครั้ง", { desk.reuse(p) }, kind = ButtonKind.Line)
        PillButton("แชร์", { send { context.share(it, p.type, p.prompt.take(60)) } }, kind = ButtonKind.Line)
        PillButton("ลบภาพนี้", { dropping = true }, kind = ButtonKind.Danger)
    }
    AskDialog(dropping, { dropping = false }, "ลบภาพนี้ออกจากเครื่องไหม", "ลบภาพนี้", { dropping = false; scope.launch { desk.remove(p) } }, kind = ButtonKind.Delete, cancel = "เก็บไว้")
}

@Composable
private fun Others(now: ShelfPicture) = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    val desk = ImageDesk
    Hairline()
    Text("แตะภาพเพื่อดู ติ๊กมุมขวาบนเพื่อเลือกส่งไปตัดคลิปพร้อมกัน", style = Type.Sm, color = Palette.Ink2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        desk.all.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { p -> key(p.id) { Small(p, p.id == now.id, p.id in desk.picked, Modifier.weight(1f)) } }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Small(p: ShelfPicture, now: Boolean, on: Boolean, modifier: Modifier) = Box(modifier.aspectRatio(1f).then(if (now) Modifier.border(2.dp, Palette.Ink, Corner.field) else Modifier).padding(if (now) 4.dp else 0.dp)) {
    val desk = ImageDesk
    NetImage(Uri.fromFile(p.path).toString(), Modifier.fillMaxSize().press(Corner.tile, label = "ดูภาพ") { desk.shown = p.id }.semantics { selected = now }, description = p.prompt, shape = Corner.tile, fill = Palette.N100)
    Box(
        Modifier.align(Alignment.TopEnd).size(48.dp).press(Corner.pill, role = Role.Checkbox) { desk.flip(p.id) }.semantics { contentDescription = if (on) "เอาออกจากการส่งไปตัดคลิป" else "เลือกส่งไปตัดคลิป"; selected = on },
        contentAlignment = Alignment.Center,
    ) { if (on) Tick() else Spacer(Modifier.size(22.dp).background(Palette.Card, Corner.pill).border(1.5.dp, Palette.N300, Corner.pill)) }
}

/** a found picture is free as long as its maker is named */
@Composable
private fun Credits(lines: List<String>) = Fill {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column {
            Text("เครดิตภาพจากคลัง", style = Type.Base.medium)
            Text("วางไว้ใต้โพสต์ ตามเงื่อนไขของผู้ถ่ายภาพ", style = Type.Sm, color = Palette.Ink2)
        }
        lines.forEach { Text(it, style = Type.Sm, color = Palette.N700) }
        CompositionLocalProvider(LocalGround provides Ground.Desk) { PillButton("คัดลอก", { context.copyText(lines.joinToString("\n"), "คัดลอกแล้ว") }, kind = ButtonKind.Line, size = ButtonSize.Small) }
    }
}
