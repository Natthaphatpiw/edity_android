package com.edity.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.GoogleSignIn
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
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
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav

/** The ways into this account: the password, Google, Apple. One has to stay */
@Composable
fun LinkedAccountsScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val list = resource("ways in", on = "ways in") { waysIn() }
    val link = action("link")
    val cut = action("cut")
    var cutting by remember { mutableStateOf<WayIn?>(null) }

    fun unlink(way: WayIn) = cut.run {
        try {
            way.cut()
            Toasts.show("ยกเลิกการเชื่อมบัญชีแล้ว")
            list.refresh()
        } catch (e: ApiException) {
            if (!e.needsFreshSignIn) throw e
            Toasts.show("เข้าสู่ระบบอีกครั้งก่อน แล้วลองใหม่")
            nav.signInAgain { list.reload() }
        }
        cutting = null
    }

    Page("วิธีเข้าสู่ระบบที่เชื่อมไว้", onBack = nav::back, onRefresh = list::refresh) {
        loaded(list, skeleton = { Skeleton(Modifier.fillMaxWidth().height(180.dp), Corner.card) }) { all ->
            item {
                EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 4.dp)) {
                    ListRow("อีเมลและรหัสผ่าน", sub = if (all.any { it.isPassword }) "ใช้งานได้" else "ยังไม่ได้ตั้งรหัสผ่าน", icon = DuoIcon.Shield, onClick = { nav.open(AccountRoute.ChangePassword) })
                    all.filter { !it.isPassword }.forEach { way ->
                        Hairline()
                        ListRow(way.name, sub = "เชื่อมไว้แล้ว", icon = DuoIcon.Link) {
                            if (all.size > 1) PillButton("ยกเลิก", { cut.error = null; cutting = way }, Modifier.semantics { contentDescription = "ยกเลิกการเชื่อม ${way.name}" }, kind = ButtonKind.Line, size = ButtonSize.Small)
                        }
                    }
                }
            }
            if (GoogleSignIn.available && all.none { it.providerId == "google" }) item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PillButton("เชื่อมบัญชี Google", {
                        link.run {
                            if (GoogleSignIn.link(context)) {
                                Toasts.show("เชื่อม Google แล้ว")
                                list.refresh()
                            }
                        }
                    }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, busy = link.busy)
                    Text("ใช้บัญชี Google ที่อีเมลตรงกับบัญชีนี้", Modifier.padding(horizontal = 4.dp), Type.Sm, Palette.Ink2)
                    link.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
                }
            }
            if (all.size < 2) item { Text("เชื่อมวิธีเข้าสู่ระบบอื่นก่อน จึงจะยกเลิกวิธีนี้ได้", Modifier.padding(horizontal = 4.dp), Type.Sm, Palette.Ink2) }
        }
    }

    val way = kept(cutting)
    AskDialog(
        cutting != null, { cutting = null }, "ยกเลิกการเชื่อม ${way?.name.orEmpty()}", "ยกเลิกการเชื่อม", { way?.let(::unlink) },
        kind = ButtonKind.Delete, cancel = "ไม่ยกเลิก", busy = cut.busy, content = cut.error?.let { { Notice(it.message, tone = NoticeTone.Bad) } },
    )
}
