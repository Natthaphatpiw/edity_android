package com.edity.app.start

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.Hosts
import com.edity.app.core.media.openLink
import com.edity.app.design.ButtonSize
import com.edity.app.design.Heading
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Sky
import com.edity.app.design.SkyBackground
import com.edity.app.design.Star
import com.edity.app.design.Text
import com.edity.app.design.Type

/** this version no longer works with the server: nothing else can be opened */
@Composable
fun UpdateScreen() {
    val context = LocalContext.current
    SkyBackground(Sky.Tall) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp).align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            Star(size = 200.dp, bob = true)
            Heading("อัปเดตแอปก่อนใช้ต่อ", Modifier.padding(top = 24.dp), style = Type.Xl2, align = TextAlign.Center)
            Text(
                AppConfig.now.message.ifBlank { "รุ่นที่ใช้อยู่เก่าเกินไปแล้ว งานและเครดิตของคุณอยู่ครบ" },
                Modifier.padding(top = 6.dp, bottom = 28.dp).widthIn(max = 340.dp), color = Palette.N700, align = TextAlign.Center,
            )
            PillButton("อัปเดตแอป", { context.openLink(AppConfig.now.storeUrl.ifBlank { Hosts.web }) }, Modifier.widthIn(max = 420.dp).fillMaxWidth(), size = ButtonSize.Large)
        }
    }
}
