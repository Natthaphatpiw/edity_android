package com.edity.app.make.home

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import com.edity.app.core.media.pickMedia
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.PillButton
import com.edity.app.design.Star
import com.edity.app.design.grown
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.CutOrder
import com.edity.app.make.studio.ClipsPart
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute

/** the first screen of a wide window: the box for the clips to cut on the left, what is [next] on the right with น้อง Edity standing behind it */
@Composable
internal fun HomeDesk(next: @Composable () -> Unit) = HomePair({
    Box {
        // its feet stay behind the card
        Star(Modifier.align(Alignment.TopEnd), size = 148.dp)
        Column(Modifier.padding(top = 132.dp)) { next() }
    }
}) {
    val nav = LocalNav.current
    val pick = pickMedia(PickVisualMedia.VideoOnly, CutOrder.CLIPS) { CutDesk.addClips(it) }
    fun cut(follows: Boolean) {
        CutDesk.change { copy(follows = follows) }
        nav.open(MakeRoute.Studio())
    }
    Question()
    EdityCard {
        ClipsPart(pick)
        Spacer(Modifier.weight(1f))
        Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PillButton("ตัดตามต้นแบบ", { cut(follows = true) }, Modifier.weight(1f), size = ButtonSize.Large)
            PillButton("ให้ Edity คิดให้", { cut(follows = false) }, Modifier.weight(1f), kind = ButtonKind.Line, size = ButtonSize.Large)
        }
    }
}

/**
 * [main] with [side] at its right, which keeps the width of a phone's card; under each other where the reader's text
 * needs the room. Both end on one line: the last thing in [main] grows for that. [level]: they begin on one too; [main]
 * is then one card that can say how tall it will be, so nothing in it scrolls sideways.
 */
@Composable
internal fun HomePair(side: @Composable () -> Unit, level: Boolean = false, main: @Composable () -> Unit) {
    val least = 290.dp * grown
    Layout(listOf(main, side)) { (mains, sides), constraints ->
        val gap = Gap.roundToPx()
        val beside = besideWidth(constraints.maxWidth.toDp(), least)?.roundToPx()
        if (beside == null) {
            val all = (mains + sides).map { it.measure(constraints.copy(minHeight = 0)) }
            layout(constraints.maxWidth, all.sumOf { it.height } + gap) {
                all.foldIndexed(0) { i, y, p -> (if (i == all.lastIndex) y + gap else y).also { p.place(0, it) } + p.height }
            }
        } else {
            val room = constraints.maxWidth - gap - beside
            val most = if (level) mains.single().maxIntrinsicHeight(room) else 0
            val right = sides.single().measure(Constraints(beside, beside, most))
            val first = mains.dropLast(1).map { it.measure(Constraints(room, room)) }
            val above = first.sumOf { it.height }
            val card = mains.last().measure(Constraints(room, room, (right.height - above).coerceAtLeast(0)))
            val tall = above + card.height
            layout(constraints.maxWidth, tall) {
                first.fold(0) { y, p -> p.place(0, y); y + p.height }
                card.place(0, above)
                right.place(room + gap, tall - right.height)
            }
        }
    }
}

private val Gap = 18.dp

/** how wide the part at the right is in a page of [width]; null: there is no room for two */
internal fun besideWidth(width: Dp, least: Dp): Dp? =
    if (width - Gap < least * 2.3f) null else (width * 0.335f).coerceIn(least, maxOf(356.dp, least))
