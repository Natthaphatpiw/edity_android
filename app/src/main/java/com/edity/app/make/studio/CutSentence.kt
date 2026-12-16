package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.core.session.Session
import com.edity.app.core.upload.text
import com.edity.app.design.BottomSheet
import com.edity.app.design.Corner
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.OptionCard
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.make.cut.CutCost
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.CutOrder
import com.edity.app.make.cut.freeAi
import kotlinx.coroutines.flow.first

/** The order as one sentence. The sky words are the choices of the studio; a press changes them */
@Composable
internal fun CutSentence() {
    val order = CutDesk.order
    var vibes by rememberSaveable { mutableStateOf(false) }
    var tiers by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("แตะคำสีฟ้าเพื่อเปลี่ยน", style = Type.Sm.medium, color = Palette.Ink2)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (order.follows) Plain("ช่วยตัดคลิปตามต้นแบบ") else {
                Plain("ช่วยตัดคลิปแนว")
                SkyWord(CutOrder.vibes.first { it.first == order.vibe }.second, "แนวคลิป") { vibes = true }
            }
            Plain("ยาว")
            MenuWord(CutOrder.lengths, order.seconds, "ความยาว") { CutDesk.change { copy(seconds = it) } }
            Plain("ลง")
            MenuWord(CutOrder.platforms, order.platform, "ลงที่") { CutDesk.change { copy(platform = it) } }
            Plain("โหมด")
            SkyWord(CutOrder.tiers.first { it.first == order.tier }.second, "โหมดตัดต่อ") { tiers = true }
        }
    }
    VibeSheet(vibes) { vibes = false }
    TierSheet(tiers) { tiers = false }
}

@Composable
private fun Plain(text: String) = Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { Text(text, style = Type.Xl.medium) }

@Composable
private fun <K> MenuWord(options: List<Pair<K, String>>, now: K, label: String, onPick: (K) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        SkyWord(options.first { it.first == now }.second, label) { open = true }
        Menu(open, { open = false }, options.map { (k, text) -> MenuItem(text, glyph = if (k == now) Glyph.Check else null) { open = false; onPick(k) } })
    }
}

/** a word that can be changed: sky ground, dots below */
@Composable
internal fun SkyWord(text: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier.background(Palette.NoteSky, Corner.tile).press(Corner.tile, label = "เปลี่ยน$label", onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 12.dp).semantics { contentDescription = "$label $text" },
        contentAlignment = Alignment.Center,
    ) { Text(text, Modifier.dots(), style = Type.Xl) }
}

private fun Modifier.dots() = drawBehind {
    val y = size.height - 1.dp.toPx()
    drawLine(Palette.Ink, Offset(0f, y), Offset(size.width, y), 2.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(0.1f, 4.5.dp.toPx())))
}

@Composable
private fun VibeSheet(open: Boolean, onClose: () -> Unit) = BottomSheet(open, onClose, "แนวคลิป") {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((id, name) in CutOrder.vibes) {
            // the description without its own name in front
            val text = if (id.isEmpty()) "Edity เลือกแนวจากคำสั่งและเนื้อหาคลิป" else Labels.stylePresets[id]?.substringAfter(" — ")
            OptionCard(name, CutDesk.order.vibe == id, {
                CutDesk.change { copy(vibe = id, platform = if (id == "lemon8-minimal") "lemon8" else platform) }
                onClose()
            }, text = text)
        }
    }
}

@Composable
private fun TierSheet(open: Boolean, onClose: () -> Unit) {
    val order = CutDesk.order
    val cost = CutCost(order)
    BottomSheet(open, onClose, "โหมดตัดต่อ") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((id, name) in CutOrder.tiers) OptionCard(
                name, order.tier == id, { CutDesk.change { copy(tier = id) }; onClose() },
                text = if (id == "pro") "ดูคลิปและตรวจงานละเอียดทุกขั้น เหมาะกับงานลูกค้าและคลิปสำคัญ" else "ตัดไวและประหยัดเครดิตลงราว 30% โดยยังวางแผนตัดต่อระดับโปรครบถ้วน",
                foot = if (Session.freeAi) null else cost.clip(id)?.let { "ประมาณ $it เครดิต" },
            )
            if (!Session.freeAi && cost.pictures + cost.extras > 0) cost.total?.let { total ->
                Column(Modifier.padding(top = 8.dp)) {
                    PairRow("ตัดแบบ${CutOrder.tiers.first { it.first == order.tier }.second}", "${cost.clip(order.tier)} เครดิต")
                    if (cost.pictures > 0) PairRow("รูป ${order.pictures.size} รูป", "บวกราว ${cost.pictures}")
                    if (cost.extras > 0) PairRow("คลิปรอง ${order.extras.size} คลิป", "บวกราว ${cost.extras}")
                    Hairline(Modifier.padding(vertical = 6.dp))
                    PairRow("ใช้ประมาณ", "$total เครดิต", strong = true)
                }
            }
        }
    }
}
