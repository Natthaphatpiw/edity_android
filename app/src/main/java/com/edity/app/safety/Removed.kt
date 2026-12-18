package com.edity.app.safety

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.ClipTemplate
import com.edity.app.core.generated.CreatorService
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.OrderMessage
import com.edity.app.core.generated.OrderReview
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.generated.StylePack
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type

// What an admin took down after a report. Only its owner still gets it, with the time it went (docs/MOBILE_API.md 4.21)

val OrderMessage.removed get() = !removedAt.isNullOrEmpty()
val OrderReview.removed get() = !removedAt.isNullOrEmpty()
val JobPost.removed get() = !removedAt.isNullOrEmpty()
val ServiceCard.removed get() = !removedAt.isNullOrEmpty()
val CreatorService.removed get() = !removedAt.isNullOrEmpty()
val ClipTemplate.removed get() = !removedAt.isNullOrEmpty()
val StylePack.removed get() = !removedAt.isNullOrEmpty()

/** how far its picture fades on a shelf */
fun Modifier.dimmed(removed: Boolean) = if (removed) alpha(0.6f) else this

/** the same in a word, where a line does not fit */
const val REMOVED = "ทีม Edity นำออกแล้ว"

@Composable
fun RemovedTag() = Tag(REMOVED, tone = TagTone.Bad)

/** The line beside it, in the same words as the website and the other phone. [what] a key of [Labels.removedNotes] */
@Composable
fun RemovedNote(what: String, modifier: Modifier = Modifier) = RemovedLine(Labels.removedNotes[what].orEmpty(), modifier)

/** red like a problem, and unlike one it is not read out by itself: it was there before the screen opened */
@Composable
fun RemovedLine(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.fillMaxWidth().background(Palette.BadTint, Corner.field).padding(horizontal = 16.dp, vertical = 12.dp), style = Type.Sm, color = Palette.Bad)
