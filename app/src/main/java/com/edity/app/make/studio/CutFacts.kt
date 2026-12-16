package com.edity.app.make.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CompileStats
import com.edity.app.core.generated.ImageCredit
import com.edity.app.core.media.openLink
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.Icon
import com.edity.app.design.ListRow
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.shared.copyText
import java.util.Locale
import kotlin.math.roundToInt

/** what went into this cut, counted from the project itself, and where its pictures come from */
@Composable
internal fun CutFacts(stats: CompileStats, credits: List<ImageCredit>) {
    var open by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Heading("ในคลิปนี้", style = Type.Lg.semibold)
        stats.lines.forEach {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Glyph.Check, size = 16.dp, tint = Palette.Good, weight = 3f)
                NumberText(it, style = Type.Sm)
            }
        }
        if (credits.isNotEmpty()) ListRow("ที่มาของภาพประกอบ ${credits.size} ภาพ", onClick = { open = true })
    }
    val context = LocalContext.current
    BottomSheet(
        open, { open = false }, "ที่มาของภาพประกอบ", help = if (credits.any { it.source in Free }) "ภาพจากคลังฟรีต้องใส่เครดิตใต้โพสต์" else null,
        bottom = { PillButton("คัดลอกเครดิต", { context.copyText(credits.joinToString("\n") { it.line }, "คัดลอกแล้ว") }, Modifier.fillMaxWidth(), size = ButtonSize.Large, glyph = Glyph.Copy) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            credits.forEach { c ->
                val page = c.pageUrl
                if (page == null) Text(c.line, Modifier.padding(vertical = 8.dp), style = Type.Sm)
                else Text(c.line, Modifier.fillMaxWidth().press(Corner.tile, label = "เปิดหน้าของภาพ") { context.openLink(page) }.padding(vertical = 12.dp), style = Type.Sm, color = Palette.SkyDeep)
            }
            if (credits.any { it.source == "openverse" }) Text("ค้นภาพผ่าน Openverse ซึ่งไม่ได้รับรองหรือเกี่ยวข้องกับ Edity", Modifier.padding(top = 8.dp), style = Type.Xs, color = Palette.Ink2)
        }
    }
}

private val Free = setOf("openverse", "wikimedia")

/** the line that belongs under the post */
internal val ImageCredit.line: String
    get() = if (source == "gemini" || source == "openai") "ภาพประกอบสร้างด้วย AI ($creator)"
    else "“$title” โดย $creator ($license) ${if (source == "openverse") "ผ่าน Openverse" else "จาก Wikimedia Commons"}"

private val CompileStats.lines: List<String>
    get() {
        fun some(n: Double?, text: String) = if ((n ?: 0.0) > 0) "$text ${n!!.whole}" else null
        val less = originalDuration - finalDuration
        return listOfNotNull(
            if (less > 0.5) "ตัดช่วงไม่จำเป็นออก ${String.format(Locale.US, "%.1f", less)} วิ" else null,
            "ยาว ${finalDuration.roundToInt()} วิ",
            if (captions > 0) "ซับ ${captions.whole} บรรทัด" else null,
            some(texts, "ข้อความ/เฮดไลน์"),
            if (music > 0) "เพลงประกอบ" else null,
            some(sfx, "เสียงเอฟเฟกต์"),
            some(zooms, "ซูมเน้น"),
            some(stickers + effects, "สติกเกอร์/เอฟเฟกต์"),
            some(images, "ภาพประกอบ"),
            some(overlays, "คลิปรอง/ซ้อนภาพ"),
        )
    }
