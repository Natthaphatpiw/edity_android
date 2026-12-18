package com.edity.app.hub

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.ChannelStats
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.design.AskDialog
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.Undo
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.hub.channel.ChannelLink
import com.edity.app.hub.channel.ClipDraft
import com.edity.app.hub.channel.ClipSheet
import com.edity.app.hub.channel.ClipsCard
import com.edity.app.hub.channel.HistoryCard
import com.edity.app.hub.channel.NowCard
import com.edity.app.hub.channel.NumbersForm
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.jsonSaver

/**
 * The numbers of the creator's own TikTok: read from TikTok once it is connected, typed in until then. Only the
 * creator sees them; nothing here goes to the profile, the media kit or a ranking.
 */
@Composable
fun ChannelScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val stats = resource("channel") { Api.get<ChannelStats>("/v1/hub/channel") }
    val connect = action("connect channel")
    val read = action("read channel")
    val forget = action("forget channel")
    /** days and clips off the list, and not yet at the server: they may still come back */
    val leaving = retain("leaving") { mutableStateListOf<String>() }
    var numbers by rememberSaveable { mutableStateOf(false) }
    var clip by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(ClipDraft()) }
    var forgetting by rememberSaveable { mutableStateOf(false) }

    val back = ChannelLink.answer
    LaunchedEffect(back) {
        if (back == null) return@LaunchedEffect
        ChannelLink.answer = null
        if (back.code == null) Toasts.show("ยังไม่ได้เชื่อม TikTok ใส่ตัวเลขเองต่อได้")
        else connect.run { stats.data = ChannelLink.handIn(back); Toasts.show("เชื่อม TikTok แล้ว") }
    }
    fun drop(key: String, said: String, path: String) {
        leaving += key
        nav.offerUndo(said, { leaving -= key }) {
            try { stats.data = Api.delete(path) } catch (e: ApiException) { Toasts.show("ลบไม่สำเร็จ ยังอยู่ครบ (${e.message})") }
            leaving -= key
        }
    }
    // today's numbers and a clip's link can be typed in again: a deletion of theirs that waits goes out first
    fun typeNumbers() { Undo.settle(); numbers = true }
    fun typeClip(d: ClipDraft) { Undo.settle(); draft = d; clip = true }
    val ask = { connect.run { ChannelLink.ask(context) } }

    Page("สถิติช่อง TikTok", sub = "คุณเห็นหน้านี้คนเดียว", onRefresh = { stats.refresh() }) {
        loaded(stats, { EdityCard { SkeletonRows(5) } }) { all ->
            val s = all.copy(days = all.days.filter { it.day !in leaving }, clips = all.clips.filter { it.id !in leaving })
            val typed = s.source == "manual"
            if (s.source == "none") item("start") {
                EdityCard {
                    CardHead("เริ่มจากตัวเลขวันนี้", sub = "เปิดหน้าโปรไฟล์ TikTok ของคุณ แล้วใส่ตัวเลขที่เห็น กลับมาใส่สัปดาห์ละครั้ง กราฟจะค่อย ๆ ขึ้นเอง")
                    Column(Modifier.padding(top = 18.dp)) { NumbersForm(s, "บันทึกตัวเลขวันนี้") { stats.data = it } }
                    if (s.canConnect) {
                        Hairline(Modifier.padding(vertical = 18.dp))
                        Text("หรือให้ TikTok ส่งตัวเลขมาเอง", style = Type.Base.medium)
                        Text("อนุญาตครั้งเดียว Edity อ่านยอดของช่องและคลิปล่าสุดวันละครั้ง โพสต์แทนคุณไม่ได้", style = Type.Sm, color = Palette.Ink2)
                        CallError(connect.error, Modifier.padding(top = 12.dp))
                        PillButton(if (connect.busy) "กำลังต่อกับ TikTok" else "เชื่อม TikTok", ask, Modifier.fillMaxWidth().padding(top = 14.dp), kind = ButtonKind.Line, busy = connect.busy)
                    }
                }
            } else {
                item("now") {
                    NowCard(
                        s, typed, connect, read, onType = ::typeNumbers, onConnect = ask, onForget = { forget.error = null; forgetting = true },
                        onRead = { read.run { stats.data = Api.post("/v1/hub/channel/refresh") } },
                    )
                }
                item("history") { HistoryCard(s.days, typed) { drop(it.day, "ลบตัวเลขวันที่ ${thDate(it.day)} แล้ว", "/v1/hub/channel/days/${it.day}") } }
                item("clips") { ClipsCard(s.clips, typed, onAdd = { typeClip(ClipDraft()) }, onEdit = { typeClip(ClipDraft.of(it)) }) }
            }
        }
    }

    val typed = stats.data?.source == "manual"
    BottomSheet(numbers, { numbers = false }, "ตัวเลขวันนี้", help = "ดูได้ที่หน้าโปรไฟล์ TikTok ของคุณ") {
        stats.data?.let { s -> NumbersForm(s, "บันทึก") { stats.data = it; numbers = false } }
    }
    ClipSheet(clip, draft, { draft = it }, { clip = false }, onDelete = {
        clip = false
        draft.id?.let { drop(it, "ลบ “${draft.title}” แล้ว", "/v1/hub/channel/clips/$it") }
    }) { stats.data = it }
    AskDialog(
        forgetting, { forgetting = false }, if (typed) "ลบสถิติทั้งหมด" else "ยกเลิกการเชื่อม TikTok", if (typed) "ลบสถิติ" else "ยกเลิกการเชื่อม",
        { forget.run { Undo.settled(); stats.data = Api.delete("/v1/hub/channel"); forgetting = false } },
        text = if (typed) "ตัวเลขทุกวันและทุกคลิปในหน้านี้จะถูกลบ เอากลับมาไม่ได้" else "Edity จะเลิกอ่านช่องของคุณ และลบตัวเลขที่เก็บไว้ทั้งหมด กราฟย้อนหลังเอากลับมาไม่ได้",
        kind = ButtonKind.Delete, cancel = "ไว้ก่อน", busy = forget.busy,
    ) { forget.error?.let { Notice(it.message, tone = NoticeTone.Bad) } }
}
