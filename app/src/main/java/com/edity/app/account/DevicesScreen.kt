package com.edity.app.account

import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.Direction
import android.icu.text.RelativeDateTimeFormatter.RelativeUnit
import android.icu.util.ULocale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.dateTime
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.json
import com.edity.app.core.session.Auth
import com.edity.app.core.session.Session
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Skeleton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.kept
import com.edity.app.design.loaded
import com.edity.app.nav.LocalNav
import java.time.Duration
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.decodeFromJsonElement

/** one session of this account, as the sign-in host lists it */
@Serializable
private class Device(val id: String = "", val token: String = "", val userAgent: String? = null, val createdAt: String? = null) {
    /** the session this phone is using right now */
    val isThis get() = token == Session.apiToken

    /** "Chrome, Windows" out of the long text a browser sends */
    val name: String
        get() {
            val u = userAgent.orEmpty()
            fun first(list: List<Pair<String, String>>) = list.firstOrNull { it.first in u }?.second
            if (u.startsWith("Edity/")) return if ("Android" in u) "แอป Edity, Android" else "แอป Edity, iPhone"
            return listOfNotNull(first(Browsers) ?: "ไม่ทราบเบราว์เซอร์", first(Systems)).joinToString(", ")
        }
}

private val Browsers = listOf(
    "Edg" to "Microsoft Edge", "OPR/" to "Opera", "SamsungBrowser" to "Samsung Internet", "Line/" to "LINE", "FBAN" to "Facebook", "CriOS" to "Chrome",
    "Chrome/" to "Chrome", "FxiOS" to "Firefox", "Firefox/" to "Firefox", "Safari/" to "Safari",
)
private val Systems = listOf("iPhone" to "iPhone", "iPad" to "iPad", "Android" to "Android", "Windows" to "Windows", "Mac OS X" to "Mac", "CrOS" to "ChromeOS", "Linux" to "Linux")

/** "เข้าสู่ระบบเมื่อ 3 ชั่วโมงที่ผ่านมา" */
private fun Device.since(): String? {
    val at = dateTime(createdAt)?.toInstant() ?: return null
    val m = Duration.between(at, Instant.now()).toMinutes().coerceAtLeast(0)
    val (n, unit) = when {
        m < 60 -> m to RelativeUnit.MINUTES
        m < 24 * 60 -> m / 60 to RelativeUnit.HOURS
        else -> m / (24 * 60) to RelativeUnit.DAYS
    }
    return "เข้าสู่ระบบเมื่อ ${RelativeDateTimeFormatter.getInstance(ULocale("th_TH")).format(n.toDouble(), Direction.LAST, unit)}"
}

private enum class Leave(val title: String, val text: String) {
    Others("ออกจากระบบเครื่องอื่นทั้งหมด", "ทุกเครื่องยกเว้นเครื่องนี้จะต้องเข้าสู่ระบบใหม่"),
    All("ออกจากระบบทุกเครื่อง", "รวมเครื่องนี้ด้วย ทุกเครื่องจะต้องเข้าสู่ระบบใหม่"),
}

/** Where this account is signed in, and signing the others out */
@Composable
fun DevicesScreen() {
    val nav = LocalNav.current
    val list = resource("devices") { AppJson.decodeFromJsonElement<List<Device>>(Auth.withSession("GET", "/list-sessions")).sortedWith(compareByDescending<Device> { it.isThis }.thenByDescending { it.createdAt }) }
    val leave = action("leave")
    var leaving by rememberSaveable { mutableStateOf<String?>(null) }
    var asking by rememberSaveable { mutableStateOf<Leave?>(null) }
    fun revoke(d: Device) {
        leaving = d.id
        leave.run {
            Auth.withSession("POST", "/revoke-session", json("token" to d.token))
            Toasts.show("ออกจากระบบเครื่องนั้นแล้ว")
            list.refresh()
        }
    }
    fun go(what: Leave) = leave.run {
        Auth.withSession("POST", "/revoke-other-sessions")
        asking = null
        if (what == Leave.All) return@run nav.signOut()
        Toasts.show("ออกจากระบบเครื่องอื่นแล้ว")
        list.refresh()
    }
    Page("อุปกรณ์ที่เข้าสู่ระบบอยู่", onRefresh = list::refresh) {
        loaded(list, skeleton = { Skeleton(Modifier.fillMaxWidth().height(220.dp), Corner.card) }) { all ->
            item(key = "list") {
                EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 4.dp)) {
                    all.forEachIndexed { i, d ->
                        if (i > 0) Hairline()
                        ListRow(d.name, sub = if (d.isThis) "เครื่องนี้" else d.since(), icon = DuoIcon.Screen) {
                            if (!d.isThis) PillButton("ออก", { revoke(d) }, Modifier.semantics { contentDescription = "ออกจากระบบ ${d.name}" }, kind = ButtonKind.Line, size = ButtonSize.Small, busy = leave.busy && leaving == d.id)
                        }
                    }
                }
            }
            item(key = "leave") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    leave.error?.takeIf { asking == null }?.let { Notice(it.message, tone = NoticeTone.Bad) }
                    if (all.size > 1) PillButton(Leave.Others.title, { leave.error = null; asking = Leave.Others }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
                    PillButton(Leave.All.title, { leave.error = null; asking = Leave.All }, Modifier.fillMaxWidth(), kind = ButtonKind.Danger, size = ButtonSize.Large)
                }
            }
        }
        // the sign-in host shows this list only to someone who signed in within the last day
        if (list.error != null && list.error?.offline != true) item(key = "fresh") {
            Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("หน้านี้เปิดได้เมื่อเพิ่งเข้าสู่ระบบภายใน 1 วัน ถ้าเข้ามานานกว่านั้น เข้าสู่ระบบอีกครั้งก่อน", style = Type.Sm, color = Palette.N700)
                PillButton("เข้าสู่ระบบอีกครั้ง", { nav.signInAgain { list.reload() } }, kind = ButtonKind.Line)
            }
        }
    }
    val what = kept(asking)
    AskDialog(asking != null, { asking = null }, what?.title.orEmpty(), "ออกจากระบบ", { what?.let(::go) }, text = what?.text, kind = ButtonKind.Delete, busy = leave.busy, content = leave.error?.let { e -> { Notice(e.message, tone = NoticeTone.Bad) } })
}
