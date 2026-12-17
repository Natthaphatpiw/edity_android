package com.edity.app.start

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.edity.app.core.store.Store
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Ground
import com.edity.app.design.Heading
import com.edity.app.design.LinkButton
import com.edity.app.design.LocalGround
import com.edity.app.design.Logo
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Sky
import com.edity.app.design.SkyBackground
import com.edity.app.design.Space
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.nav.LocalNav
import com.edity.app.nav.StartRoute

/** what somebody sees the first time they open the app. Going back or "ลองดูก่อน" both lead to the home page */
@Composable
fun WelcomeScreen() {
    LaunchedEffect(Unit) { Store.welcomed = true }
    SkyBackground(Sky.Tall) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val high = maxHeight
            if (high < 520.dp) Row(Modifier.fillMaxSize().safeDrawingPadding().padding(Space.screen), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Star(size = min(high * 0.6f, 240.dp), bob = true) }
                Panel(Modifier.weight(1.2f).background(Palette.Card, Corner.card))
            } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().statusBarsPadding()) {
                    val short = maxHeight < 300.dp
                    Logo(Modifier.align(Alignment.TopCenter).padding(top = if (short) 8.dp else maxHeight * 0.1f), height = if (short) 32.dp else 48.dp)
                    // it stands behind the panel, which covers its feet
                    val room = maxHeight - if (short) 44.dp else 110.dp
                    if (room > 72.dp) Star(Modifier.align(Alignment.BottomCenter).offset(y = 14.dp), size = min(room * 1.02f, min(maxWidth * 0.78f, 340.dp)))
                }
                // as high as its words need: every way in is on the screen at once, and น้อง Edity gets what is left
                Panel(Modifier.heightIn(max = high - 96.dp).fillMaxWidth().background(Palette.Card, Corner.sheet).navigationBarsPadding())
            }
        }
    }
}

@Composable
private fun Panel(modifier: Modifier) {
    val nav = LocalNav.current
    val bonus = signupBonus()
    CompositionLocalProvider(LocalGround provides Ground.Card) {
        Column(
            modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 30.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Heading("มีคลิปที่ชอบ\nให้ Edity ตัดตามได้เลย", style = Type.Xl3, align = TextAlign.Center)
            Text("ได้คลิปพร้อมโพสต์ แล้วแก้ต่อได้ทุกชิ้น", Modifier.padding(top = 6.dp, bottom = 24.dp), color = Palette.Ink2, align = TextAlign.Center)
            Column(Modifier.widthIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PillButton("สมัครสมาชิก", { nav.open(StartRoute.SignUp()) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                PillButton("ลองดูก่อน", { nav.leaveStart() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            }
            if (bonus != null) Text("สมัครใหม่ได้ $bonus เครดิตฟรี", Modifier.padding(top = 14.dp), style = Type.Sm, color = Palette.Ink2)
            LinkButton("มีบัญชีอยู่แล้ว? เข้าสู่ระบบ", { nav.open(StartRoute.SignIn()) })
        }
    }
}
