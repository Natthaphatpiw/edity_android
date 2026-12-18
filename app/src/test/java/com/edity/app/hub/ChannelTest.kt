package com.edity.app.hub

import com.edity.app.core.generated.ChannelClip
import com.edity.app.core.generated.ChannelDay
import com.edity.app.core.generated.ChannelStats
import com.edity.app.core.net.AppJson
import com.edity.app.hub.channel.ChannelNumber
import com.edity.app.hub.channel.ClipDraft
import com.edity.app.hub.channel.ClipOrder
import com.edity.app.hub.channel.NumbersDraft
import com.edity.app.hub.channel.averageOf
import com.edity.app.hub.channel.by
import com.edity.app.hub.channel.month
import com.edity.app.hub.channel.namedDays
import com.edity.app.hub.channel.points
import com.edity.app.hub.channel.ticksFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelTest {
    private fun days(vararg d: Pair<String, Int?>) = d.map { (day, n) -> AppJson.decodeFromString<ChannelDay>("""{"day":"$day","source":"manual"${n?.let { ""","followers":$it""" }.orEmpty()}}""") }
    private fun clip(id: String, views: Int, likes: Int = 0, pct: Double? = null) =
        AppJson.decodeFromString<ChannelClip>("""{"id":"$id","url":"https://www.tiktok.com/@a/video/1","title":"$id","views":$views,"likes":$likes,"comments":0,"shares":0,"source":"manual"${pct?.let { ""","engagementPct":$it""" }.orEmpty()}}""")

    @Test fun daysWithoutTheNumberAreLeftOutNotFilledIn() {
        val p = days("2026-12-01" to 100, "2026-12-03" to null, "2026-12-09" to 140).points(ChannelNumber.Followers)
        assertEquals(listOf(100.0, 140.0), p.map { it.value })
        assertTrue(days("2026-12-01" to 100).points(ChannelNumber.Likes).isEmpty())
    }

    @Test fun theChangeIsFromNumbersThatWereReallyGiven() {
        assertNull(days("2026-12-18" to 100).points(ChannelNumber.Followers).month())
        val c = days("2026-10-01" to 10, "2026-11-20" to 80, "2026-12-18" to 100).points(ChannelNumber.Followers).month()!!
        assertEquals(20.0, c.by, 0.0)
        assertEquals(28, c.days)
        // the one before is older than a month, so there is nothing to compare with
        assertNull(days("2026-10-01" to 10, "2026-12-18" to 100).points(ChannelNumber.Followers).month())
    }

    @Test fun ticksAreRoundGoAroundTheLineAndNeverBelowZero() {
        assertEquals(listOf(2000.0, 3000.0, 4000.0, 5000.0), ticksFor(listOf(2500.0, 4210.0)))
        for (v in listOf(listOf(0.0), listOf(3.0), listOf(0.0, 1.0), listOf(12_000.0, 12_080.0), listOf(182_000.0), listOf(7.0, 999_999_999.0))) {
            val t = ticksFor(v)
            assertTrue("$v $t", t.first() >= 0 && t.first() <= v.min() && t.last() >= v.max() && t.size in 3..5)
            assertEquals("whole numbers $t", t, t.map { Math.rint(it) })
        }
    }

    @Test fun theNewestDayAlwaysHasItsNameAndNoTwoTouch() {
        assertEquals(listOf(4, 2, 0), namedDays(listOf(0f, 30f, 60f, 90f, 120f), 50f))
        assertEquals(listOf(1), namedDays(listOf(0f, 10f), 50f))
    }

    @Test fun clipsAreComparedByWhatPeopleDid() {
        val all = listOf(clip("a", 100, 10, 10.0), clip("b", 900, 20, 2.2), clip("c", 0))
        assertEquals("abc", all.by(ClipOrder.New).joinToString("") { it.id })
        assertEquals("bac", all.by(ClipOrder.Views).joinToString("") { it.id })
        assertEquals("abc", all.by(ClipOrder.Engagement).joinToString("") { it.id })
        // 30 of 1000 views, not the middle of 10% and 2.2%
        assertEquals(500.0 to 3.0, averageOf(all))
        assertNull(averageOf(all.take(1)))
    }

    @Test fun aClipKeepsItsDayWhenItsNumbersChange() {
        val c = clip("a", 100).copy(postedAt = "2026-12-13T17:00:00.000Z")
        assertEquals("2026-12-14", ClipDraft.of(c).postedAt)
        assertTrue(ClipDraft.of(c).ready)
        assertFalse(ClipDraft(url = "https://example.com/1", views = 10.0).ready)
        assertFalse(ClipDraft(url = c.url).ready)
    }

    @Test fun anEmptyFieldIsNotSentAsZero() {
        val stats = AppJson.decodeFromString<ChannelStats>("""{"source":"none","canConnect":false,"days":[],"clips":[],"profile":{"url":"https://www.tiktok.com/@a","followers":1200}}""")
        val f = NumbersDraft.of(stats)
        assertTrue(f.ready)
        assertEquals("https://www.tiktok.com/@a", f.input.account)
        assertNull(f.input.likes)
        assertNull(f.input.videos)
    }
}
