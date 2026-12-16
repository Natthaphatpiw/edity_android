package com.edity.app.market

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.upload.text
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium

/** The structured part of a brief as a list of facts; nothing when the brand only wrote prose */
@Composable
internal fun BriefFacts(brief: WrittenBrief, modifier: Modifier = Modifier, evergreen: Boolean = false, threeHooks: Boolean = false) {
    if (brief.isEmpty && !evergreen && !threeHooks) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (brief.product.isNotEmpty()) Fact("สินค้า", brief.product)
        if (brief.sellingPoints.isNotEmpty()) Fact("ต้องพูดถึง") { Points(brief.sellingPoints) }
        if (brief.mustShow.isNotEmpty()) Fact("ต้องเห็นในคลิป", brief.mustShow)
        if (brief.bannedClaims.isNotEmpty()) Fact("ห้ามพูดหรือเขียน") { Points(brief.bannedClaims, strong = true) }
        if (brief.seconds > 0) Fact("ความยาว", "ประมาณ ${brief.seconds} วินาที")
        if (threeHooks) Fact("ช่วงเปิดคลิป", Wish.ThreeHooksSub)
        if (evergreen) Fact("อายุคลิป", Wish.EvergreenSub)
        if (brief.extra.isNotEmpty()) Fact("เพิ่มเติม", brief.extra)
    }
}

@Composable
internal fun Fact(name: String, text: String) = Fact(name) { Text(text) }

@Composable
internal fun Fact(name: String, value: @Composable () -> Unit) = Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
    Text(name, style = Type.Sm, color = Palette.Ink2)
    value()
}

/** a plain list of sentences with the house dash */
@Composable
internal fun Points(items: List<String>, modifier: Modifier = Modifier, strong: Boolean = false, small: Boolean = false) {
    val style = if (small) Type.Sm else Type.Base
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Spacer(Modifier.padding(top = if (small) 11.dp else 12.dp).size(10.dp, 2.dp).background(Palette.N400, Corner.pill))
                Text(line, Modifier.weight(1f), style = if (strong) style.medium else style)
            }
        }
    }
}
