package com.edity.app.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlinx.coroutines.launch

/**
 * What a touch looks like: ink spreads from the finger and fades, kept inside the control's shape.
 * The Material ripple is a library this project does not have, so this is our own.
 */
class InkPress(private val color: Color = Palette.Ink, private val strength: Float = 0.07f) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = InkPressNode(interactionSource, color, strength)
    override fun equals(other: Any?) = other is InkPress && other.color == color && other.strength == strength
    override fun hashCode() = color.hashCode() * 31 + strength.hashCode()

    companion object {
        val OnLight = InkPress()
        val OnInk = InkPress(Color.White, 0.18f)
    }
}

private class InkPressNode(private val source: InteractionSource, private val color: Color, private val strength: Float) : Modifier.Node(), DrawModifierNode {
    private val reach = Animatable(0f)
    private val alpha = Animatable(0f)
    private val focus = Animatable(0f)
    private var from = Offset.Unspecified

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collect { i ->
                when (i) {
                    is PressInteraction.Press -> {
                        from = i.pressPosition
                        launch { alpha.animateTo(strength, tween(60)) { invalidateDraw() } }
                        launch { reach.snapTo(0.2f); reach.animateTo(1f, tween(260)) { invalidateDraw() } }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> launch { alpha.animateTo(0f, tween(240)) { invalidateDraw() } }
                    is FocusInteraction.Focus -> launch { focus.animateTo(strength, tween(120)) { invalidateDraw() } }
                    is FocusInteraction.Unfocus -> launch { focus.animateTo(0f, tween(120)) { invalidateDraw() } }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (focus.value > 0f) drawRect(color.copy(alpha = focus.value))
        if (alpha.value <= 0f) return
        val at = if (from == Offset.Unspecified) center else from
        val far = hypot(maxOf(at.x, size.width - at.x), maxOf(at.y, size.height - at.y))
        drawCircle(color.copy(alpha = alpha.value), radius = far * reach.value, center = at)
    }
}

/** makes a shape pressable: clips the ink to [shape] and tells TalkBack what it is */
@Composable
fun Modifier.press(
    shape: Shape,
    enabled: Boolean = true,
    label: String? = null,
    role: Role? = Role.Button,
    onInk: Boolean = false,
    onClick: () -> Unit,
): Modifier = clip(shape).clickable(
    interactionSource = null,
    indication = if (onInk) InkPress.OnInk else InkPress.OnLight,
    enabled = enabled,
    onClickLabel = label,
    role = role,
    onClick = onClick,
)

/** the same for a row of a list: the ink reaches a little past the words on both sides */
@Composable
fun Modifier.pressRow(enabled: Boolean = true, label: String? = null, role: Role? = Role.Button, onClick: () -> Unit): Modifier =
    layout { measurable, constraints ->
        val out = RowInk.roundToPx()
        val wide = constraints.maxWidth + 2 * out
        val p = measurable.measure(constraints.copy(minWidth = wide, maxWidth = wide))
        layout(constraints.maxWidth, p.height) { p.place(-out, 0) }
    }.press(Corner.field, enabled, label, role, onClick = onClick).padding(horizontal = RowInk)

/** the row of a list whose page stands beside the list: white under it, as far as the ink of a [pressRow] goes */
internal fun Modifier.chosenRow(): Modifier = drawBehind {
    val out = RowInk.toPx()
    drawRoundRect(Palette.Card, Offset(-out, 0f), Size(size.width + 2 * out, size.height), CornerRadius(16.dp.toPx()))
}

internal val RowInk = 10.dp
