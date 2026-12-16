package com.edity.app.start

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.Online
import com.edity.app.design.Corner
import com.edity.app.design.Motion
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.floatShadow
import com.edity.app.design.medium

/** for as long as there is no network, above the tab bar or a page's main button */
@Composable
fun OfflineNotice(modifier: Modifier = Modifier) {
    AnimatedVisibility(!Online.now, modifier, enter = fadeIn(Motion.normal()), exit = fadeOut(Motion.normal())) {
        Text(
            "ไม่มีอินเทอร์เน็ต ข้อมูลที่เห็นอาจไม่ใช่ล่าสุด",
            Modifier
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
                .floatShadow(Corner.pill)
                .background(Palette.Card, Corner.pill)
                .border(1.5.dp, Color.White, Corner.pill)
                .heightIn(min = 40.dp)
                .wrapContentHeight()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = Type.Sm.medium,
        )
    }
}
