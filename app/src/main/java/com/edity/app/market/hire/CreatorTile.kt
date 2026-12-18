package com.edity.app.market.hire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.generated.Labels
import com.edity.app.design.Avatar
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.market.PersonName
import com.edity.app.market.top
import com.edity.app.shared.Facts
import com.edity.app.shared.PlatformMarks
import com.edity.app.shared.RatingText

/** One creator in the directory: who they are, the channel that matters most, what they charge. The star keeps them */
@Composable
internal fun CreatorTile(c: CreatorCard, modifier: Modifier = Modifier, onClick: () -> Unit) {
    EdityCard(modifier, onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(c.name, c.avatar, size = 56.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PersonName(c.name, c.verified, c.demo, promoted = c.boosted == true)
                Facts("@${c.handle}", c.city)
                Facts(*(c.categories.take(2).map { Labels.marketCategories[it] } + c.styles.take(2).map { Labels.contentStyles[it] }).toTypedArray())
            }
            SaveStar(c, Modifier.offset(x = 10.dp, y = (-10).dp))
        }
        Text(c.tagline.ifEmpty { c.bio }, Modifier.padding(top = 10.dp), style = Type.Sm, maxLines = 2)
        val top = c.platforms.top
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (top == null) Text("ยังไม่ได้ใส่ช่องทาง", style = Type.Sm, color = Palette.Ink2)
            else {
                PlatformMarks(listOf(top.platform), Modifier.padding(top = 2.dp), size = 16.dp)
                Facts(
                    "${count(top.followers)} ผู้ติดตาม", if (top.avgViews > 0) "ดูเฉลี่ย ${count(top.avgViews)}" else null,
                    if (c.platforms.size > 1) "อีก ${c.platforms.size - 1} ช่องทาง" else null,
                    c.score?.let { "Edity Score ${it.whole}/100" }, Labels.availability[c.availability],
                )
            }
        }
        Spacer(Modifier.weight(1f)) // in a row of cards the prices stand on one line
        Fill(Modifier.padding(top = 14.dp), PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            val large = LocalDensity.current.fontScale > 1.4f // the price gets a line of its own
            if (large) RatingText(c.rating, c.reviewCount)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!large) RatingText(c.rating, c.reviewCount, Modifier.weight(1f))
                if (c.rateFrom > 0) {
                    Text("เริ่มต้น", style = Type.Sm, color = Palette.Ink2)
                    NumberText(baht(c.rateFrom), style = Type.Xl.semibold)
                } else Text("ยังไม่ระบุราคา", style = Type.Sm, color = Palette.Ink2)
            }
        }
    }
}
