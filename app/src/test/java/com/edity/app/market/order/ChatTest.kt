package com.edity.app.market.order

import com.edity.app.core.generated.OrderMessage
import com.edity.app.core.generated.PageInfo
import com.edity.app.core.net.Paged
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatTest {
    private fun said(ids: IntRange) = ids.map { OrderMessage(id = "m$it", text = "ข้อความ $it") }
    private val Chat.ids get() = messages.map { it.id.drop(1).toInt() }

    @Test fun opensWithTheNewest() {
        val chat = Chat.of(null, said(61..100), PageInfo("before 61", 100.0))
        assertEquals((61..100).toList(), chat.ids)
        assertEquals("before 61", chat.older)
        assertEquals(100.0, chat.total, 0.0)
    }

    @Test fun olderOnesGoAbove() {
        val chat = Chat.of(null, said(61..100), PageInfo("before 61", 100.0)).withOlder(Paged(said(21..60), 100.0, "before 21"))
        assertEquals((21..100).toList(), chat.ids)
        assertEquals("before 21", chat.older)
        val all = chat.withOlder(Paged(said(1..20), 100.0))
        assertEquals((1..100).toList(), all.ids)
        assertNull(all.older)
    }

    @Test fun aMessageComesOnce() {
        val chat = Chat.of(null, said(61..100), PageInfo("before 61", 100.0)).withOlder(Paged(said(30..62), 100.0, "before 30"))
        assertEquals((30..100).toList(), chat.ids)
    }

    @Test fun aNewAnswerKeepsWhatWasReadFurtherBack() {
        val read = Chat.of(null, said(61..100), PageInfo("before 61", 100.0)).withOlder(Paged(said(21..60), 100.0, "before 21"))
        val chat = Chat.of(read, said(63..102), PageInfo("before 63", 102.0))
        assertEquals((21..102).toList(), chat.ids)
        assertEquals("before 21", chat.older)
        assertEquals(102.0, chat.total, 0.0)
    }

    @Test fun theSamePageAgainChangesNothing() {
        val first = Chat.of(null, said(61..100), PageInfo("before 61", 100.0))
        assertEquals(first, Chat.of(first, said(61..100), PageInfo("before 61", 100.0)))
    }

    @Test fun tooManyNewOnesStartAgainInsteadOfLeavingAHole() {
        val read = Chat.of(null, said(61..100), PageInfo("before 61", 100.0)).withOlder(Paged(said(21..60), 100.0, "before 21"))
        val chat = Chat.of(read, said(151..190), PageInfo("before 151", 190.0))
        assertEquals((151..190).toList(), chat.ids)
        assertEquals("before 151", chat.older)
    }

    @Test fun aServerWithoutPagesSendsEverything() {
        val chat = Chat.of(null, said(1..12), null)
        assertNull(chat.older)
        assertEquals(12.0, chat.total, 0.0)
    }

    @Test fun anEmptyChat() {
        val chat = Chat.of(null, emptyList(), PageInfo(null, 0.0))
        assertEquals(emptyList<Int>(), chat.ids)
        assertNull(chat.older)
    }
}
