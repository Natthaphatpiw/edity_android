package com.edity.app.design

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The numbers behind holding, undoing, pulling a row aside and the badge, without a finger or a screen */
class TouchTest {
    private fun HoldRing.hold(ms: Int, frame: Float = 16f): Int {
        var times = 0
        var left = ms.toFloat()
        while (left > 0) { if (pass(minOf(frame, left))) times++; left -= frame }
        return times
    }

    @Test fun aHoldCountsOnceAndOnlyWhenTheRingIsFull() {
        val ring = HoldRing()
        ring.down()
        assertEquals(0, ring.hold(880))
        assertEquals(1, ring.hold(40))
        // a finger that stays does not delete twice
        assertEquals(0, ring.hold(3000))
        assertEquals(1f, ring.part)
    }

    @Test fun lettingGoEarlyDoesNothingAndEmptiesTheRing() {
        val ring = HoldRing()
        ring.down()
        ring.hold(600)
        ring.up()
        assertFalse(ring.resting)
        assertEquals(0, ring.hold(HoldRing.BACK.toInt() + 16))
        assertTrue(ring.resting)
        // the next press starts from nothing
        ring.down()
        assertEquals(0, ring.hold(600))
        assertEquals(1, ring.hold(320))
    }

    private class Offers {
        val log = ArrayList<String>()
        val line = UndoLine()
        fun of(name: String, place: Any? = "list") = UndoLine.Offer(place, { log += "$name back" }, { log += "$name gone"; null })
    }

    @Test fun whatWasTakenAwayComesBackOrGoesButNeverBoth() = with(Offers()) {
        val a = of("a")
        line.offer(a)
        line.takeBack(a)
        line.settle()
        assertEquals(listOf("a back"), log)
        val b = of("b")
        line.offer(b)
        line.settle()
        line.takeBack(b)
        line.settle()
        assertEquals(listOf("a back", "b gone"), log)
    }

    @Test fun theNextOneSendsTheOneBeforeAndItsLateUndoIsNobodys() = with(Offers()) {
        val a = of("a")
        val b = of("b")
        line.offer(a)
        line.offer(b)
        assertEquals(listOf("a gone"), log)
        // a tap on the first toast while it was fading
        line.takeBack(a)
        assertEquals(b, line.waiting)
        line.takeBack(b)
        assertEquals(listOf("a gone", "b back"), log)
    }

    @Test fun anotherScreenEndsTheOfferAndTheSameOneDoesNot() = with(Offers()) {
        line.offer(of("a"))
        line.at("list")
        assertEquals(emptyList<String>(), log)
        line.at("home")
        assertEquals(listOf("a gone"), log)
        assertNull(line.waiting)
    }

    /** today's numbers are deleted and typed in again before the offer is over: the deletion must not come after them */
    @Test fun whatIsPutInAgainWaitsForTheDeletionToBeAnswered() = runBlocking {
        val log = ArrayList<String>()
        val line = UndoLine()
        fun delete(day: String, ms: Long) = UndoLine.Offer("channel", { log += "$day back" }) { launch { delay(ms); log += "$day deleted" } }
        line.offer(delete("17", 60))
        line.offer(delete("18", 20))
        line.settled()
        log += "18 saved"
        assertEquals(listOf("18 deleted", "17 deleted", "18 saved"), log)
        // nothing is left that could go out later
        line.settled()
        assertEquals(3, log.size)
    }

    @Test fun aRowIsPulledOnlyByAFlatMovement() {
        assertNull(SwipeRules.sideways(-6f, 3f, 18f))
        assertEquals(true, SwipeRules.sideways(-30f, 8f, 18f))
        // a slanted scroll is the list's
        assertEquals(false, SwipeRules.sideways(-20f, 19f, 18f))
        assertEquals(false, SwipeRules.sideways(-2f, 40f, 18f))
    }

    @Test fun theEdgesOfTheScreenBelongToTheBackGesture() {
        assertFalse(SwipeRules.isFree(20f, 1080f, 63f, 63f))
        assertFalse(SwipeRules.isFree(1030f, 1080f, 63f, 63f))
        assertTrue(SwipeRules.isFree(540f, 1080f, 63f, 63f))
        // three buttons instead of gestures: the whole row can be pulled
        assertTrue(SwipeRules.isFree(5f, 1080f, 0f, 0f))
    }

    @Test fun aRowStopsAtItsActionsAndNeverGoesRight() {
        assertEquals(0f, SwipeRules.place(50f, 200f))
        assertEquals(-120f, SwipeRules.place(-120f, 200f))
        assertEquals(-220f, SwipeRules.place(-300f, 200f), 0.01f)
    }

    @Test fun aFlickDecidesElseTheHalf() {
        assertTrue(SwipeRules.opens(-20f, -900f, 200f, 800f))
        assertFalse(SwipeRules.opens(-190f, 900f, 200f, 800f))
        assertTrue(SwipeRules.opens(-110f, 0f, 200f, 800f))
        assertFalse(SwipeRules.opens(-90f, 0f, 200f, 800f))
    }

    @Test fun aBadgeJumpsOnlyWhenItsCountGoesUp() {
        val c = Counted()
        assertFalse("not asked yet", c.wentUp(null))
        assertFalse("the first answer", c.wentUp(3))
        assertFalse(c.wentUp(3))
        assertFalse("read", c.wentUp(1))
        assertTrue(c.wentUp(2))
        // signed out and in again: a first answer once more
        assertFalse(c.wentUp(null))
        assertFalse(c.wentUp(5))
    }

    @Test fun aFieldSpeaksUpOnceItWasLeftOrTheButtonAsks() {
        assertFalse("typing for the first time", speaksUp("0812", left = false, asked = false))
        assertTrue(speaksUp("0812", left = true, asked = false))
        assertFalse("passed by empty", speaksUp("", left = true, asked = false))
        assertTrue(speaksUp("", left = false, asked = true))
    }
}
