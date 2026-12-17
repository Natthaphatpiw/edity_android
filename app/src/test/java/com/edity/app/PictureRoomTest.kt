package com.edity.app

import com.edity.app.editor.draw.Keep
import com.edity.app.editor.draw.PictureRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PictureRoomTest {
    private val gb = 1L shl 30

    @Test fun smallPhonesHoldFewerPictures() {
        val small = PictureRoom.of(2 * gb, low = false)
        val middle = PictureRoom.of(4 * gb, low = false)
        val large = PictureRoom.of(8 * gb, low = false)
        assertTrue(small.stills < middle.stills && middle.stills < large.stills)
        assertEquals(small, PictureRoom.of(8 * gb, low = true))
        // a full HD export still reads its pictures sharp
        assertTrue(small.longest >= 1920)
    }

    @Test fun oldestGoesFirst() {
        val gone = ArrayList<Int>()
        val k = Keep<Int>(100) { gone += it }
        repeat(5) { i -> k.next(); k.put(i, i, 30) }
        // 120 is over the limit, so it goes down to three quarters of it at once; 90 fits again
        assertEquals(listOf(0, 1), gone)
        assertNull(k[1])
        assertNotNull(k[4])
    }

    /** eight photos on one screen must not push each other out, or every frame would read them all again */
    @Test fun whatIsOnScreenStays() {
        val gone = ArrayList<Int>()
        val k = Keep<Int>(100) { gone += it }
        repeat(3) {
            k.next()
            for (i in 0 until 8) if (k[i] == null) k.put(i, i, 30)
        }
        assertTrue(gone.isEmpty())
        k.next(); k.next(); k.next()
        k.put(99, 99, 30)
        assertEquals((0 until 7).toList(), gone)
        assertNotNull(k[99])
    }
}
