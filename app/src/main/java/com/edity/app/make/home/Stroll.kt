package com.edity.app.make.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.edity.app.core.state.retain
import com.edity.app.core.store.Store
import com.edity.app.design.Corner
import com.edity.app.design.Figure
import com.edity.app.design.Figure.figure
import com.edity.app.design.FigurePose
import com.edity.app.design.press
import com.edity.app.design.standsStill
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/**
 * When น้อง Edity walks, rests and turns around, and how its parts stand meanwhile. Seconds go in, a place and a pose
 * come out; it knows nothing of the screen. The numbers of the walk are the website's (walkCycle, STRIDE and blink there).
 *
 * It only ever stops, turns or starts with both legs under the body. Together with a ground speed that follows the leg
 * that is down, that is what keeps the feet from sliding.
 */
internal class Stroll(private val chance: Random = Random.Default) {
    /** where it stands between the two ends: 0 left, 1 right */
    var place = 0.72f
        private set
    val pose = FigurePose()
    /** it stopped for good and has come to rest: no more pictures are needed */
    var settled = true
        private set

    private enum class Doing { Walk, Turn, Rest }
    private var doing = Doing.Rest
    private var halted = false
    private var heading = 1f
    /** seconds of what it is doing now */
    private var since = 0f
    private var rest = 0f
    private var steps = 0
    /** how far into the step it is, 0 to 1, and which leg is the one in the air */
    private var part = 0f
    private var rightUp = false
    /** how much the walk lifts it, and how much life is in the standing figure: both glide in and out */
    private var lift = 0f
    private var life = 0f
    private var clock = 0f

    val walking get() = doing == Doing.Walk
    val turning get() = doing == Doing.Turn

    /** off it goes, without waiting for the end of a rest */
    fun go() {
        halted = false
        settled = false
        rest = 0f
    }

    /** finishes the step it is in, and then stays */
    fun halt() { halted = true }

    /** stands at once, as it does where nothing may move */
    fun stand() {
        settled = true
        doing = Doing.Rest
        part = 0f
        lift = 0f
        life = 0f
        clock = 0f
        pose.turn = heading
        draw()
    }

    /** [room] is the way from one end to the other in picture px */
    fun pass(seconds: Float, room: Float) {
        if (settled) return
        clock += seconds
        since += seconds
        when (doing) {
            Doing.Walk -> walk(seconds, room)
            Doing.Turn -> if (since >= GLIDE) doing = Doing.Walk
            Doing.Rest -> if (!halted && since >= rest) start(room)
        }
        val glide = seconds / GLIDE
        lift = toward(lift, if (doing == Doing.Walk) 1f else 0f, glide)
        life = toward(life, if (halted) 0f else 1f, glide)
        pose.turn = toward(pose.turn, heading, glide * 2)
        if (halted && doing == Doing.Rest && lift == 0f && life == 0f && pose.turn == heading) settled = true
        draw()
    }

    private fun start(room: Float) {
        doing = Doing.Walk
        since = 0f
        steps = chance.nextInt(STEPS_LEAST, STEPS_MOST + 1)
        // now and then it goes back the way it came
        if (chance.nextFloat() < 0.3f || !fits(room)) turn()
    }

    private fun turn() {
        heading = -heading
        doing = Doing.Turn
        since = 0f
    }

    /** the next step ends on the card */
    private fun fits(room: Float) = place + heading * STEP / room in 0f..1f

    private fun walk(seconds: Float, room: Float) {
        // no room for a step
        if (room < STEP) return stop()
        val before = ground(part)
        part += seconds / STEP_TIME
        val over = part - 1
        place = (place + heading * (ground(part.coerceAtMost(1f)) - before) / room).coerceIn(0f, 1f)
        if (over < 0) return
        part = 0f
        rightUp = !rightUp
        steps--
        if (halted || steps <= 0) return stop()
        if (!fits(room)) return turn()
        part = over
        place += heading * ground(over) / room
    }

    /** The way that is covered [part] into a step, in picture px: an even pace, held back a little where the weight goes from one leg to the other */
    private fun ground(part: Float) = STRIDE * (HALF_TURN * part + 0.25f * sin(2 * HALF_TURN * part))

    private fun stop() {
        doing = Doing.Rest
        since = 0f
        rest = REST_LEAST + chance.nextFloat() * (REST_MOST - REST_LEAST)
    }

    private fun draw() {
        val phase = HALF_TURN * if (rightUp) part + 1 else part
        val s = sin(phase)
        val c = cos(phase)
        pose.legL = s * 19f
        pose.legR = -pose.legL
        pose.liftL = c.coerceAtLeast(0f) * 10f * lift
        pose.liftR = (-c).coerceAtLeast(0f) * 10f * lift
        val idle = life * (1 - lift)
        pose.bodyY = -abs(c) * 7f * lift + sin(clock * 1.7f) * 2.2f * idle
        pose.bodyRot = s * 1.6f
        pose.blink = blink(clock) * life
        val glance = bump(clock % 9.5f, 6.2f, 8.4f) * idle
        pose.lookX = 0.7f * glance
        pose.lookY = 0.1f * glance
        pose.sparks = 1f + bump(clock % 6.8f, 5.6f, 6.1f) * 0.18f * idle
    }

    private fun toward(now: Float, to: Float, by: Float) = if (abs(to - now) <= by) to else now + sign(to - now) * by
    private fun bump(t: Float, from: Float, to: Float) = if (t <= from || t >= to) 0f else sin((t - from) / (to - from) * HALF_TURN)
    private fun blink(t: Float) = (t % 4.3f).let { if (it < 0.16f) sin(it / 0.16f * HALF_TURN) else 0f }

    companion object {
        private const val HALF_TURN = PI.toFloat()
        /** radians of the walk in a second (a step is half a turn), and the ground in picture px that the legs cover in one */
        const val PACE = 7.4f
        const val STRIDE = 23f
        /** the ground and the time of one step */
        const val STEP = HALF_TURN * STRIDE
        const val STEP_TIME = HALF_TURN / PACE
        /** a walk of 2 to 5 seconds, a rest of 4 to 8 */
        const val STEPS_LEAST = 5
        const val STEPS_MOST = 10
        const val REST_LEAST = 4f
        const val REST_MOST = 8f
        /** the seconds one thing takes to become the next */
        const val GLIDE = 0.28f
    }
}

/** the person tapped it to stay where it is */
private var stays by Store.flag("home.stays", false)

/**
 * Puts น้อง Edity on the upper edge of [card], where it walks up and down. A tap makes it stay, another lets it go on.
 * It stands still, and is only a picture, where animations are off or the battery is being saved. Each moment costs a new
 * picture and nothing more: the place is read by the layer and the pose while drawing.
 */
@Composable
internal fun StrolledOn(card: @Composable () -> Unit) {
    val stroll = retain("stroll") { Stroll() }
    var staying by remember { mutableStateOf(stays) }
    val able = !standsStill() && !savesBattery()
    val frame = remember { mutableIntStateOf(0) }
    var seen by remember { mutableStateOf(false) }
    val owner = LocalLifecycleOwner.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = (High * Figure.RATIO).coerceAtMost(maxWidth)
        val room = (maxWidth - wide) / wide * Figure.WIDE
        LaunchedEffect(able, staying, room, owner) {
            if (!able) { stroll.stand(); frame.intValue++; return@LaunchedEffect }
            if (staying) stroll.halt() else stroll.go()
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                snapshotFlow { seen }.collectLatest { on ->
                    var last = 0L
                    while (on && !stroll.settled) withFrameNanos { now ->
                        // a frame that came late is not caught up with: nobody saw it
                        stroll.pass(if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f), room)
                        last = now
                        frame.intValue++
                    }
                }
            }
        }
        Box(Modifier.padding(top = High - Sunk)) { card() }
        Box(
            Modifier
                .graphicsLayer { frame.intValue; translationX = stroll.place * (maxWidth - wide).toPx() }
                .size(wide, High)
                .onGloballyPositioned { seen = it.boundsInWindow().height > 0f }
                .figure { frame.intValue; stroll.pose }
                .then(
                    if (!able) Modifier
                    else Modifier.press(Corner.card) { staying = !staying; stays = staying }.semantics { contentDescription = if (staying) "ให้น้อง Edity เดิน" else "ให้น้อง Edity หยุดเดิน" },
                ),
        )
    }
}

/** how high it stands, and how far its feet reach over the edge of the card */
private val High = 100.dp
private val Sunk = 3.dp

@Composable
private fun savesBattery(): Boolean {
    val context = LocalContext.current
    val power = remember { context.getSystemService(PowerManager::class.java) }
    var saves by remember { mutableStateOf(power.isPowerSaveMode) }
    DisposableEffect(power) {
        val told = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { saves = power.isPowerSaveMode } }
        ContextCompat.registerReceiver(context, told, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        saves = power.isPowerSaveMode
        onDispose { context.unregisterReceiver(told) }
    }
    return saves
}
