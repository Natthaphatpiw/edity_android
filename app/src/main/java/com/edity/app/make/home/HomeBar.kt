package com.edity.app.make.home

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.BuildConfig
import com.edity.app.core.AppConfig
import com.edity.app.core.Waiting
import com.edity.app.core.format.number
import com.edity.app.core.generated.User
import com.edity.app.core.media.openLink
import com.edity.app.core.session.Session
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.Logo
import com.edity.app.design.Notice
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.press
import com.edity.app.design.raised
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.GalleryRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.StartRoute

/** the name, what is left to spend, and the bell */
@Composable
internal fun HomeBar() {
    val nav = LocalNav.current
    val user = Session.user
    var bell by rememberSaveable { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        // debug builds: a long press opens every component of the design folder
        Logo(Modifier.padding(start = 4.dp).then(if (BuildConfig.DEBUG) Modifier.pointerInput(nav) { detectTapGestures(onLongPress = { nav.open(GalleryRoute) }) } else Modifier))
        Spacer(Modifier.weight(1f))
        if (user == null) SkyPill("เข้าสู่ระบบ") { nav.open(StartRoute.SignIn()) }
        else {
            SkyPill(creditLabel(user), low = user.status == "active" && user.credits <= 0) { nav.open(AccountRoute.Credits) }
            RoundIconButton("การแจ้งเตือน", { bell = true }, icon = DuoIcon.Bell, badge = Waiting.total)
        }
    }
    WaitingSheet(bell) { bell = false }
}

/** what is left to spend, in words the account's state allows */
fun creditLabel(user: User) = when (user.status) {
    "trial" -> "ทดลองใช้ฟรี"
    "suspended" -> "พักการใช้ AI"
    else -> "${number(user.credits)} เครดิต"
}

@Composable
private fun SkyPill(text: String, low: Boolean = false, onClick: () -> Unit) {
    Box(Modifier.raised(Corner.pill).press(Corner.pill, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 18.dp), contentAlignment = Alignment.Center) {
        NumberText(text, style = Type.Sm.medium, color = if (low) Palette.Bad else Palette.Ink)
    }
}

/** a line from the team, or that a newer app is there */
@Composable
internal fun TeamNotice() {
    val context = LocalContext.current
    val config = AppConfig.now
    val newer = config.update == "offer" && config.storeUrl.isNotBlank()
    Notice(config.message.ifBlank { "มีแอปรุ่นใหม่แล้ว" }, action = if (newer) "อัปเดต" else null, onAction = { context.openLink(config.storeUrl) })
}
