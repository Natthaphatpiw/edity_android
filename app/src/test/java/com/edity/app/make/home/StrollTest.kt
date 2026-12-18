package com.edity.app.make.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class StrollTest {
    private val frame = 1 / 60f
    private val room = 1500f

    /** one thing it did: walking (with the turns on the way) or resting, and for how long */
    private fun days(seed: Int, seconds: Int = 600, look: (Stroll) -> Unit = {}): List<Pair<Boolean, Float>> {
        val s = Stroll(Random(seed)).apply { go() }
        val out = ArrayList<Pair<Boolean, Float>>()
        var since = 0f
        var was = true
        repeat((seconds / frame).toInt()) {
            s.pass(frame, room)
            look(s)
            val goes = s.walking || s.turning
            if (goes != was) { out += was to since; since = 0f; was = goes }
            since += frame
        }
        return out
    }

    @Test fun itWalksTwoToFiveSecondsAndRestsFourToEight() {
        val all = (1..5).flatMap { days(it) }
        val (walks, rests) = all.partition { it.first }
        assertTrue(walks.size > 100)
        walks.forEach { assertTrue("a walk of ${it.second}", it.second in 1.95f..5.05f) }
        rests.forEach { assertTrue("a rest of ${it.second}", it.second in 3.95f..8.05f) }
    }

    @Test fun itStaysOnTheCardTurnsAtTheEndsAndLooksWhereItGoes() {
        var least = 1f
        var most = 0f
        for (seed in 1..6) { var before = 0.72f; days(seed) { s ->
            assertTrue(s.place in 0f..1f)
            val by = s.place - before
            if (by != 0f) assertTrue("walks backwards", by > 0 == s.pose.turn > 0)
            before = s.place
            least = minOf(least, s.place)
            most = maxOf(most, s.place)
        } }
        // it uses the whole edge
        assertTrue("$least to $most", least < 0.1f && most > 0.9f)
    }

    /** The foot that is down moves back under the body as fast as the body goes on. A leg is 110 picture px from hip to sole */
    @Test fun theFootThatIsDownStaysWhereItIs() {
        var planted = 0f
        var left: Boolean? = null
        var worst = 0f
        days(3) { s ->
            val p = s.pose
            val swing = if (p.liftL > 0f) p.legR else p.legL
            val foot = s.place * room + sin(swing * PI / 180).toFloat() * 110f * p.turn
            val down = p.liftL == 0f
            if (!s.walking || left != down) { left = down; planted = foot }
            worst = maxOf(worst, abs(foot - planted))
        }
        // one of these px is a fifth of a dp
        assertTrue("slides $worst px", worst < 4f)
    }

    @Test fun aTapLetsItFinishItsStepAndThenNothingRuns() {
        val s = Stroll(Random(1)).apply { go() }
        repeat(40) { s.pass(frame, room) }
        assertTrue(s.walking)
        s.halt()
        var frames = 0
        while (!s.settled) { s.pass(frame, room); frames++ }
        assertTrue("$frames frames", frames * frame < 1f)
        val there = s.place
        s.pass(5f, room)
        assertEquals(there, s.place)
        with(s.pose) { listOf(legL, legR, liftL, liftR, bodyY, bodyRot, blink, sparks - 1).forEach { assertEquals(0f, it, 0.001f) } }
        // and it goes on from there
        s.go()
        repeat(60) { s.pass(frame, room) }
        assertFalse(s.settled)
        assertTrue(s.place != there)
    }

    @Test fun whereNothingMayMoveItStandsAtOnce() {
        val s = Stroll(Random(1))
        assertTrue("a new one stands", s.settled)
        s.go()
        repeat(50) { s.pass(frame, room) }
        s.stand()
        assertTrue(s.settled)
        assertEquals(0f, s.pose.legL, 0.001f)
        assertEquals(1f, abs(s.pose.turn))
    }

    @Test fun onANarrowCardItOnlyStands() {
        val s = Stroll(Random(1)).apply { go() }
        repeat(2000) { s.pass(frame, 10f) }
        assertEquals(0.72f, s.place)
    }
}
