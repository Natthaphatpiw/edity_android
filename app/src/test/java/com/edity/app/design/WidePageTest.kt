package com.edity.app.design

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class WidePageTest {
    private fun cards(room: Int, grown: Float = 1f) = fitting(room.dp, 300.dp * grown, 14.dp)

    @Test fun `cards stand side by side where each keeps 300`() {
        assertEquals(2, cards(705)) // 841 with the rail
        assertEquals(2, cards(809)) // 841, a page on top
        assertEquals(3, cards(928))
        assertEquals(2, cards(927))
        assertEquals(3, cards(1088)) // as wide as a page gets
    }

    @Test fun `large text takes columns away, never the last`() {
        assertEquals(1, cards(705, 1.5f))
        assertEquals(2, cards(1088, 1.5f))
        assertEquals(1, cards(200, 1.5f))
    }

    @Test fun `covers need less`() {
        assertEquals(3, fitting(705.dp, 180.dp, 14.dp))
        assertEquals(5, fitting(1088.dp, 180.dp, 14.dp))
    }

    @Test fun `a line goes on in the next one when it is full`() {
        assertEquals(listOf(0), lineStarts(listOf(40, 40), 10, 90))
        assertEquals(listOf(0, 1), lineStarts(listOf(40, 41), 10, 90))
        assertEquals(listOf(0, 2, 3), lineStarts(listOf(40, 40, 90, 10), 10, 90))
        assertEquals(listOf(0, 1), lineStarts(listOf(200, 10), 10, 90))
        assertEquals(emptyList<Int>(), lineStarts(emptyList(), 10, 90))
    }
}
