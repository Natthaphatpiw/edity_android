package com.edity.app.hub.channel

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.count
import com.edity.app.core.format.number
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.ChannelClip
import com.edity.app.core.generated.ChannelDay
import com.edity.app.core.generated.ChannelStats
import com.edity.app.core.media.openLink
import com.edity.app.core.state.Action
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Fill
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.NetImage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.PlatformIcon
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Segmented
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.semibold
import com.edity.app.hub.money.Books
import com.edity.app.market.safeLink
import com.edity.app.shared.CallError
import com.edity.app.shared.Facts
import java.util.Locale
import kotlin.math.abs

/** the newest numbers, how far they moved in a month, and the one thing to do next */
@Composable
internal fun NowCard(s: ChannelStats, typed: Boolean, connect: Action, read: Action, onType: () -> Unit, onConnect: () -> Unit, onRead: () -> Unit, onForget: () -> Unit) = EdityCard {
    val context = LocalContext.current
    if (s.expired == true) Notice("TikTok หยุดส่งตัวเลขมาแล้ว เชื่อมใหม่เพื่ออ่านต่อ ตัวเลขเดิมยังอยู่ครบ", Modifier.padding(bottom = 12.dp), NoticeTone.Warn)
    val link = safeLink(s.url)
    if (link != null) Row(
        Modifier.press(Corner.field, label = "เปิดใน TikTok") { context.openLink(link) }.heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        PlatformIcon("tiktok", size = 18.dp)
        Text("@${s.handle.orEmpty()}", Modifier.weight(1f, fill = false), style = Type.Base.medium, maxLines = 1)
        Icon(Glyph.External, size = 16.dp, tint = Palette.Ink2)
    }
    ChannelNumber.entries.forEachIndexed { i, n ->
        val points = s.days.points(n)
        val now = points.lastOrNull() ?: return@forEachIndexed
        if (i > 0) Hairline()
        Row(Modifier.padding(vertical = 12.dp).semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(n.label, style = Type.Base)
                // left out the last time, so it is an older one
                if (now.day.toString() != s.days.last().day) Text("ของวันที่ ${thDate("${now.day}")}", style = Type.Sm, color = Palette.Ink2)
                points.month()?.let { c ->
                    val word = if (c.by == 0.0) "เท่าเดิม" else "${if (c.by > 0) "เพิ่ม" else "ลด"} ${number(abs(c.by))}"
                    Text("$word ใน ${c.days} วัน", style = Type.Sm, color = if (c.by > 0) Palette.Good else Palette.Ink2)
                }
            }
            NumberText(number(now.value), style = Type.Xl.semibold)
        }
    }
    val last = s.days.lastOrNull()
    if (last != null) Text(if (!typed && s.syncedAt != null) "อ่านจาก TikTok เมื่อ ${thDate(s.syncedAt, true)}" else "ตัวเลขของวันที่ ${thDate(last.day)}", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Ink2)
    Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CallError(read.error ?: connect.error)
        val wide = Modifier.fillMaxWidth()
        if (typed) {
            PillButton(if (last?.day == Books.today) "แก้ตัวเลขวันนี้" else "ใส่ตัวเลขวันนี้", onType, wide)
            if (s.canConnect) PillButton(if (connect.busy) "กำลังต่อกับ TikTok" else "ให้ TikTok ส่งตัวเลขมาเอง", onConnect, wide, kind = ButtonKind.Line, busy = connect.busy)
        } else if (s.expired == true) PillButton(if (connect.busy) "กำลังต่อกับ TikTok" else "เชื่อม TikTok ใหม่", onConnect, wide, busy = connect.busy)
        else PillButton(if (read.busy) "กำลังอ่านจาก TikTok" else "อ่านใหม่ตอนนี้", onRead, wide, kind = ButtonKind.Line, glyph = Glyph.Refresh, busy = read.busy, done = read.done)
        LinkButton(if (typed) "ลบสถิติทั้งหมด" else "ยกเลิกการเชื่อม TikTok", onForget)
    }
}

private const val Days = 14

/** one number as a line, and every number of every day under it */
@Composable
internal fun HistoryCard(days: List<ChannelDay>, typed: Boolean, onDelete: (ChannelDay) -> Unit) = EdityCard {
    var metric by rememberSaveable { mutableStateOf(ChannelNumber.Followers) }
    var shown by rememberSaveable { mutableIntStateOf(0) }
    val has = ChannelNumber.entries.filter { n -> days.any { n.of(it) != null } }
    val n = if (metric in has) metric else has.firstOrNull() ?: ChannelNumber.Followers
    val points = days.points(n)
    CardHead("ย้อนหลัง")
    if (has.size > 1) Segmented(has.map { it to it.label }, n, { metric = it }, Modifier.padding(top = 12.dp))
    if (points.size > 1) key(n) { Trend(points, n, Modifier.padding(top = 16.dp)) }
    else Fill(Modifier.padding(top = 12.dp)) {
        Text(points.firstOrNull()?.let { "มีตัวเลขของวันที่ ${thDate("${it.day}")} วันเดียว กราฟขึ้นเมื่อมีวันที่สอง" } ?: "ยังไม่มีตัวเลข กราฟขึ้นเมื่อมีตัวเลขสองวัน", style = Type.Sm, color = Palette.Ink2)
    }
    if (days.isEmpty()) return@EdityCard
    LinkButton(if (shown > 0) "ซ่อนตัวเลขทีละวัน" else "ดูตัวเลขทีละวัน", { shown = if (shown > 0) 0 else Days }, Modifier.padding(top = 8.dp).offset(x = (-8).dp))
    days.asReversed().take(shown).forEachIndexed { i, d ->
        key(d.day) {
            if (i > 0) Hairline()
            Row(Modifier.heightIn(min = 60.dp).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) {
                    Text(thDate(d.day), style = Type.Base.medium)
                    Facts(d.followers?.let { "ผู้ติดตาม ${number(it)}" }, d.likes?.let { "ถูกใจ ${number(it)}" }, d.videos?.let { "${number(it)} คลิป" })
                }
                if (typed) RoundIconButton("ลบตัวเลขวันที่ ${thDate(d.day)}", { onDelete(d) }, glyph = Glyph.Trash)
            }
        }
    }
    if (shown in 1 until days.size) PillButton("ดูอีก ${minOf(30, days.size - shown)} วัน", { shown += 30 }, Modifier.fillMaxWidth().padding(top = 8.dp), kind = ButtonKind.Line)
}

private const val First = 10

/** the clips side by side: which one people did something about */
@Composable
internal fun ClipsCard(clips: List<ChannelClip>, typed: Boolean, onAdd: () -> Unit, onEdit: (ChannelClip) -> Unit) = EdityCard {
    var order by rememberSaveable { mutableStateOf(ClipOrder.New) }
    var all by rememberSaveable { mutableStateOf(false) }
    CardHead(
        "คลิป", sub = averageOf(clips)?.let { (views, share) -> "ยอดดูเฉลี่ย ${count(views)} มีส่วนร่วม ${String.format(Locale.US, "%.1f", share)}%" },
        action = if (typed && clips.isNotEmpty()) ({ LinkButton("เพิ่มคลิป", onAdd, Modifier.offset(x = 8.dp)) }) else null,
    )
    if (clips.isEmpty()) {
        if (typed) EmptyState("ยังไม่มีคลิป", text = "วางลิงก์คลิปและใส่ยอดดู แล้วเทียบกันได้ว่าคลิปไหนคนดูมีส่วนร่วมมากที่สุด", icon = DuoIcon.Video, action = "เพิ่มคลิปแรก", onAction = onAdd)
        else Text("ช่องนี้ยังไม่มีคลิปสาธารณะ", Modifier.padding(top = 8.dp), style = Type.Sm, color = Palette.Ink2)
        return@EdityCard
    }
    if (clips.size > 2) Segmented(ClipOrder.entries.map { it to it.label }, order, { order = it }, Modifier.padding(top = 12.dp, bottom = 4.dp))
    val sorted = clips.by(order)
    (if (all) sorted else sorted.take(First)).forEachIndexed { i, c ->
        key(c.id) {
            if (i > 0) Hairline()
            ClipRow(c, if (typed) ({ onEdit(c) }) else null)
        }
    }
    if (!all && clips.size > First) PillButton("ดูอีก ${clips.size - First} คลิป", { all = true }, Modifier.fillMaxWidth().padding(vertical = 8.dp), kind = ButtonKind.Line)
    Hairline()
    Text("มีส่วนร่วม คือถูกใจ ความเห็น และแชร์รวมกัน ต่อยอดดู 100 ครั้ง", Modifier.padding(top = 12.dp), style = Type.Sm, color = Palette.Ink2)
}

@Composable
private fun ClipRow(c: ChannelClip, onEdit: (() -> Unit)?) {
    val context = LocalContext.current
    val large = LocalDensity.current.fontScale > 1.4f
    val link = safeLink(c.url)
    Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            (if (link != null) Modifier.press(Corner.field, label = "เปิดใน TikTok") { context.openLink(link) } else Modifier).weight(1f).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            // TikTok's own cover works for a few hours; a clip typed in has none
            if (!large) Box(Modifier.size(45.dp, 60.dp).background(Palette.N100, Corner.tile), contentAlignment = Alignment.Center) {
                PlatformIcon("tiktok", size = 18.dp)
                if (!c.thumb.isNullOrEmpty()) NetImage(c.thumb, Modifier.matchParentSize(), shape = Corner.tile, fill = Color.Transparent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(c.title, style = Type.Base.medium, maxLines = if (large) 4 else 2)
                Facts("ดู ${count(c.views)}", "ถูกใจ ${count(c.likes)}", "ความเห็น ${count(c.comments)}", "แชร์ ${count(c.shares)}", c.postedAt?.let { thDate(it) }, if (large) c.engagementPct?.let { "มีส่วนร่วม ${share(it)}" } else null)
            }
            if (!large) c.engagementPct?.let {
                Column(horizontalAlignment = Alignment.End) {
                    NumberText(share(it), style = Type.Base.semibold)
                    Text("มีส่วนร่วม", style = Type.Xs, color = Palette.Ink2, align = TextAlign.End)
                }
            }
        }
        if (onEdit != null) RoundIconButton("แก้ตัวเลขของ ${c.title}", onEdit, glyph = Glyph.Edit)
    }
}

private fun share(pct: Double) = (if (pct == Math.floor(pct)) pct.toInt().toString() else pct.toString()) + "%"
