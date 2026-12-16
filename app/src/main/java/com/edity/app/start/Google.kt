package com.edity.app.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.GoogleSignIn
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
    if (!GoogleSignIn.available) return
    val nav = LocalNav.current
    val context = LocalContext.current
    val go = action("google")
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        PillButton(
            "ดำเนินการต่อด้วย Google", { go.run { if (GoogleSignIn.signIn(context)) nav.welcomeIn() } },
            Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, busy = go.busy,
        )
        go.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Hairline(Modifier.weight(1f))
            Text("หรือ", style = Type.Sm, color = Palette.Ink2)
            Hairline(Modifier.weight(1f))
        }
    }
}
