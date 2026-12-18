package com.edity.app.nav

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavTest {
    private fun stack(vararg routes: Route) = routes.mapIndexed { i, r -> Entry(i.toLong(), r, Tab.Chat, i) }
    private val chats = MarketRoute.Chats
    private val room = MarketRoute.OrderRoom("a")
    private val person = MarketRoute.CreatorDetail("b")

    @Test fun `on a phone a chat covers the list`() {
        val s = stack(chats, room)
        assertNull(roomOf(s, wide = false))
        assertEquals(room, frontOf(s, wide = false).route)
        assertEquals(chats, behindOf(s, wide = false)?.route)
    }

    @Test fun `in a wide window it stands beside the list, and both are left together`() {
        val s = stack(chats, room)
        assertEquals(room, roomOf(s, wide = true)?.route)
        assertEquals(chats, frontOf(s, wide = true).route)
        assertNull(behindOf(s, wide = true))
        assertNull(roomOf(stack(chats), wide = true))
    }

    @Test fun `a page over the two covers both and goes back to both`() {
        val s = stack(chats, room, person)
        assertEquals(person, frontOf(s, wide = true).route)
        assertEquals(chats, behindOf(s, wide = true)?.route)
        assertEquals(room, behindOf(s, wide = false)?.route)
        assertEquals(room, roomOf(s, wide = true)?.route)
    }

    @Test fun `only chats stand beside a list`() {
        assertNull(roomOf(stack(chats, person), wide = true))
        assertNull(roomOf(stack(AccountRoute.Me, room), wide = true))
        assertEquals(room, frontOf(stack(AccountRoute.Me, room), wide = true).route)
    }

    @Test fun `choosing another chat changes the one beside the list`() {
        val nav = Nav().apply { wide = true; openTab(Tab.Chat) }
        nav.open(chats)
        nav.push(room)
        val other = MarketRoute.OrderRoom("c")
        nav.push(other)
        assertEquals(other, nav.room?.route)
        assertEquals(chats, nav.front.route)
        // the phone's back goes from it to the list
        nav.wide = false
        assertEquals(other, nav.front.route)
        nav.leave()
        assertEquals(chats, nav.front.route)
    }

    @Test fun `the back gesture leaves the pair as it is`() {
        val nav = Nav().apply { wide = true; openTab(Tab.Chat) }
        nav.push(room)
        nav.leave()
        assertEquals(Tab.Home, nav.tab)
        nav.openTab(Tab.Chat)
        assertEquals(room, nav.room?.route)
        val taps = nav.homeTaps
        nav.openTab(Tab.Chat)
        assertTrue(nav.homeTaps > taps)
        assertEquals(room, nav.room?.route)
    }
}
