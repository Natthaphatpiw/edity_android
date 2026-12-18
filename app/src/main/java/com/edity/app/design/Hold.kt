package com.edity.app.design

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.edity.app.editor.room.copy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** A hold in numbers: [FULL] ms until it counts, [BACK] ms until the ring is empty again after letting go too early. It counts once per press */
internal class HoldRing {
    /** how far the ring is, 0 to 1 */
    var part = 0f
        private set
    private var held = false
    private var counted = false
    private var from = 0f

    /** nothing moves any more */
    val resting get() = !held && part == 0f

    fun down() {
        held = true
        counted = false
        part = 0f
    }

    fun up() {
        held = false
        from = part
    }

    /** lets [ms] pass. True once, at the moment the ring is full */
    fun pass(ms: Float): Boolean {
        if (!held) {
            part = (part - from * ms / BACK).coerceAtLeast(0f)
            return false
        }
        part = (part + ms / FULL).coerceAtMost(1f)
        if (counted || part < 1f) return false
        counted = true
        return true
    }

    companion object {
        const val FULL = 900f
        const val BACK = 150f
        /** a phone that was busy for a moment must not count that moment as held */
        const val LONGEST_FRAME = 100f
    }
}

/** the ring of one control, run by the frames and not by an animation: with animations removed a hold still takes its time */
@Stable
internal class Holding(private val scope: CoroutineScope) {
    private val ring = HoldRing()
    private var job: Job? = null
    var part by mutableFloatStateOf(0f)
        private set

    fun down(onFull: () -> Unit) {
        ring.down()
        if (job?.isActive == true) return
        job = scope.launch {
            var last = withFrameMillis { it }
            while (!ring.resting) {
                val full = withFrameMillis { now -> ring.pass((now - last).toFloat().coerceAtMost(HoldRing.LONGEST_FRAME)).also { last = now; part = ring.part } }
                if (full) onFull()
            }
        }
    }

    fun up() = ring.up()
}

@Composable
internal fun rememberHolding(): Holding {
    val scope = rememberCoroutineScope()
    return remember { Holding(scope) }
}

/**
 * Pressed until the ring is full, then [onHeld]. Letting go early does nothing. Only a finger can hold: TalkBack,
 * switch access, a voice and a keyboard get [onAsk], the question that was here before.
 */
@Composable
internal fun Modifier.holds(holding: Holding, shape: Shape, label: String, enabled: Boolean = true, onInk: Boolean = false, onAsk: () -> Unit, onHeld: () -> Unit): Modifier {
    val source = remember { MutableInteractionSource() }
    val view = LocalView.current
    val ask by rememberUpdatedState(onAsk)
    val held by rememberUpdatedState(onHeld)
    return clip(shape)
        .indication(source, if (onInk) InkPress.OnInk else InkPress.OnLight)
        .semantics(mergeDescendants = true) {
            role = Role.Button
            contentDescription = label
            if (enabled) onClick(label) { ask(); true } else disabled()
        }
        .onKeyEvent { e ->
            val press = e.key == Key.Enter || e.key == Key.NumPadEnter || e.key == Key.Spacebar || e.key == Key.DirectionCenter
            if (enabled && press && e.type == KeyEventType.KeyUp) ask()
            enabled && press
        }
        .focusable(enabled, source)
        .then(
            if (!enabled) Modifier else Modifier.pointerInput(Unit) {
                detectTapGestures(onPress = { at ->
                    val press = PressInteraction.Press(at)
                    source.emit(press)
                    holding.down { view.feelHeld(); held() }
                    val lifted = tryAwaitRelease()
                    holding.up()
                    source.emit(if (lifted) PressInteraction.Release(press) else PressInteraction.Cancel(press))
                })
            },
        )
}

/** the glyph of a hold with the ring around it; the faint ring says that there is something to fill */
@Composable
internal fun HoldMark(holding: Holding, glyph: Glyph, tint: Color, size: Dp = 28.dp) {
    val still = standsStill()
    Box(
        Modifier.size(size).drawBehind {
            val w = 2.5.dp.toPx()
            val at = Offset(w / 2, w / 2)
            val box = Size(this.size.width - w, this.size.height - w)
            // with animations removed it fills in four steps instead of running
            val part = if (still) (holding.part * 4).toInt() / 4f else holding.part
            drawArc(tint.copy(alpha = 0.22f), 0f, 360f, false, at, box, style = Stroke(w))
            if (part > 0f) drawArc(tint, -90f, 360f * part, false, at, box, style = Stroke(w, cap = StrokeCap.Round))
        },
        contentAlignment = Alignment.Center,
    ) { Icon(glyph, size = size * 0.54f, tint = tint) }
}

/**
 * Takes away a file or work that does not come back. [text] tells the finger what to do ("กดค้างเพื่อลบคลิป"),
 * [label] is what a screen reader says ("ลบคลิป"); its tap goes to [onAsk], which opens the [AskDialog].
 */
@Composable
fun HoldButton(
    text: String, label: String, onAsk: () -> Unit, modifier: Modifier = Modifier, kind: ButtonKind = ButtonKind.Danger, size: ButtonSize = ButtonSize.Medium,
    glyph: Glyph = Glyph.Trash, busy: Boolean = false, enabled: Boolean = true, onHeld: () -> Unit,
) {
    val holding = rememberHolding()
    Pill(
        text, modifier, kind, size, enabled, busy,
        press = Modifier.holds(holding, Corner.pill, label, enabled && !busy, kind.dark, onAsk, onHeld),
        mark = { HoldMark(holding, glyph, LocalTint.current) },
    )
}
