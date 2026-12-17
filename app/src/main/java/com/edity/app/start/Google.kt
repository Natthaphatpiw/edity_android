package com.edity.app.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.GoogleSignIn
import com.edity.app.core.AppConfig
import com.edity.app.core.state.action
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Hairline
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.nav.LocalNav

/** the first thing in the sign-in and sign-up cards; nothing at all until the server has a client id */
@Composable
fun GoogleFirst() {
    val google = GoogleSignIn.available || AppConfig.googleBrowser
    if (!google && !AppConfig.appleBrowser) return
    val nav = LocalNav.current
    val context = LocalContext.current
    val go = action("google")
    val apple = action("apple")
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (AppConfig.appleBrowser) PillButton(
            if (apple.busy) "กำลังเปิด Apple" else "ดำเนินการต่อด้วย Apple",
            { apple.run { if (GoogleSignIn.browser(context, "apple")) nav.welcomeIn() } },
            Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = apple.busy, enabled = !go.busy,
        )
        apple.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        if (google) PillButton(
            if (go.busy) "กำลังเปิด Google" else "ดำเนินการต่อด้วย Google", {
                go.run {
                    val ok = if (GoogleSignIn.available && (!AppConfig.googleBrowser || AppConfig.now.google.androidClientId?.isNotBlank() == true))
                        GoogleSignIn.signIn(context)
                    else GoogleSignIn.browser(context)
                    if (ok) nav.welcomeIn()
                }
            },
            Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, busy = go.busy, enabled = !apple.busy, leading = { androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.edity.app.R.drawable.google_mark), null, Modifier.size(22.dp)) },
        )
        go.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Hairline(Modifier.weight(1f))
            Text("หรือใช้อีเมล", style = Type.Sm, color = Palette.Ink2)
            Hairline(Modifier.weight(1f))
        }
    }
}
