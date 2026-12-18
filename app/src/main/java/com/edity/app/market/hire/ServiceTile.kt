package com.edity.app.market.hire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.whole
import com.edity.app.core.generated.ServiceCard
import com.edity.app.design.Avatar
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.NetImage
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.Wrap
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.market.PersonName
import com.edity.app.shared.PlatformMarks
import com.edity.app.shared.RatingText

internal val ServiceCard.reach get() = creator.platforms.maxOfOrNull { it.followers } ?: 0.0

/** One service in the directory: who makes it, what it is, and what a buyer compares */
@Composable
internal fun ServiceTile(s: ServiceCard, modifier: Modifier = Modifier, onClick: () -> Unit) {
    EdityCard(modifier, onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ServiceFace(s, 56.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PersonName(s.creator.name, s.creator.verified, s.creator.demo, promoted = s.boosted == true)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlatformMarks(s.platforms.take(4), size = 16.dp)
                    if (s.reach > 0) Text("${count(s.reach)} ผู้ติดตาม", style = Type.Sm, color = Palette.Ink2)
                }
            }
        }
        Text(s.title, Modifier.padding(top = 12.dp), maxLines = 2)
        Spacer(Modifier.weight(1f)) // in a row of cards the prices stand on one line
        PriceLine(s.rating, s.reviewCount, s.creator.responseHours, s.startingPrice, Modifier.padding(top = 14.dp))
    }
}

/** the plate at the foot of a tile: reviews and speed on the left, the lowest price on the right */
@Composable
internal fun PriceLine(rating: Double, reviews: Double, hours: Double, from: Double, modifier: Modifier = Modifier) {
    Fill(modifier, PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
        val known = @Composable { m: Modifier ->
            Wrap(10.dp, m) {
                RatingText(rating, reviews)
                if (hours > 0) Text("ตอบใน ${hours.whole} ชม.", style = Type.Sm, color = Palette.Ink2)
            }
        }
        val large = LocalDensity.current.fontScale > 1.4f // the price gets a line of its own
        if (large) known(Modifier)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!large) known(Modifier.weight(1f))
            Text("เริ่มต้น", style = Type.Sm, color = Palette.Ink2)
            NumberText(baht(from), style = Type.Xl.semibold)
        }
    }
}

/** a real cover shows as a thumbnail; without one, and for samples, the creator's face leads */
@Composable
internal fun ServiceFace(s: ServiceCard, size: Dp = 52.dp) {
    if (s.creator.demo || s.cover.isEmpty()) Avatar(s.creator.name, s.creator.avatar, size = size)
    else NetImage(s.cover, Modifier.size(size), shape = Corner.field)
}

/** The same facts as one line of a short list. [named] false on a page that is already about this person */
@Composable
internal fun ServiceRow(s: ServiceCard, named: Boolean = true, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().pressRow(onClick = onClick).padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        ServiceFace(s)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(s.title, style = Type.Base.medium, maxLines = 2)
            if (named) PersonName(s.creator.name, s.creator.verified, s.creator.demo, style = Type.Sm.medium)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                PlatformMarks(s.platforms.take(4), size = 15.dp)
                RatingText(s.rating, s.reviewCount)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("เริ่มต้น", style = Type.Sm, color = Palette.Ink2)
                NumberText(baht(s.startingPrice), style = Type.Lg.semibold)
            }
        }
    }
}
