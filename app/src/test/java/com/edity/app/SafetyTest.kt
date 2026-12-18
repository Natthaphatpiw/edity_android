package com.edity.app

import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.asJson
import com.edity.app.core.net.json
import com.edity.app.market.order.OrderAct
import com.edity.app.market.order.OrderSheet
import com.edity.app.market.order.OrderView
import com.edity.app.market.order.employerNext
import com.edity.app.market.order.stepOf
import com.edity.app.safety.OtherPerson
import com.edity.app.safety.Reportable
import com.edity.app.safety.Safety
import com.edity.app.safety.blockable
import com.edity.app.safety.chats
import com.edity.app.safety.them
import com.edity.app.safety.withoutChat
import org.junit.Assert.*
import org.junit.Test

/** Report and block. The iPhone app has the same cases in `SafetyTests`, so both phones ask and tell the same */
class SafetyTest {
    private fun order(status: String, more: String = "") =
        AppJson.decodeFromString<Order>("""{"id":"o-$status","buyerId":"u1","buyerName":"Glow Lab","creatorId":"c1","creatorName":"มิ้น","status":"$status"$more}""")
    private fun room(o: Order, party: String, demo: Boolean = false) = OrderView(o, party, actingAsDemoCreator = demo)
    private val closed = ""","chatClosed":true"""
    private val closedByMe = order("awaiting_payment", """$closed,"blockId":"blk_1"""")
    private val closedByThem = order("awaiting_payment", closed)

    @Test fun aReportCarriesOnlyWhatWasSaid() {
        val message = Reportable("message", "m1", "โอนตรงได้ไหม", orderId = "o1")
        assertEquals(
            json("target" to "message", "id" to "m1", "orderId" to "o1", "reason" to "scam", "note" to "ชวนโอนนอกระบบ", "block" to true),
            message.request("scam", "  ชวนโอนนอกระบบ \n", block = true).asJson(),
        )
        assertEquals(json("target" to "job", "id" to "j1", "reason" to "spam"), Reportable("job", "j1", "งาน").request("spam", "  ", block = false).asJson())
    }

    @Test fun everyKindAndReasonHasItsWords() {
        assertEquals(listOf("user", "message", "job", "service", "review"), Labels.reportTargets.keys.toList())
        assertEquals(listOf("scam", "harassment", "sexual", "danger", "fake", "copyright", "spam", "other"), Labels.reportReasons.keys.toList())
        assertEquals(listOf("รายงานผู้ใช้", "รายงานข้อความ", "รายงานประกาศงาน", "รายงานบริการ", "รายงานรีวิว"), Labels.reportTargets.keys.map { Reportable(it, "x", "x").title })
    }

    @Test fun theOtherSideIsTheOneToBlock() {
        assertEquals(OtherPerson("u1", "Glow Lab"), room(closedByThem, "creator").them)
        assertEquals(OtherPerson("c1", "มิ้น"), room(closedByThem, "buyer").them)
        // a sample creator can be reported, and has no account to block
        val sample = room(closedByThem, "buyer", demo = true)
        assertEquals("c1", sample.them.id)
        assertNull(sample.blockable)
    }

    @Test fun aClosedChatLeavesTheListAndPaidWorkStays() {
        val all = listOf(order("in_progress"), order("awaiting_payment", closed), order("draft_submitted", closed), order("completed", closed), order("cancelled", closed), order("disputed", closed))
        assertEquals(listOf("o-in_progress"), all.chats.map { it.id })
        assertEquals(listOf("o-draft_submitted", "o-disputed"), all.withoutChat.map { it.id })
    }

    @Test fun anUnpaidOrderCannotGoOn() {
        val mine = stepOf(room(closedByMe, "buyer"), checking = null, skipsParcel = false)
        assertEquals("ออเดอร์นี้ไปต่อไม่ได้", mine.title)
        assertNull(mine.main)
        assertEquals(listOf(OrderAct.Open(OrderSheet.Cancel)), mine.links.map { it.act })
        assertTrue(mine.text.orEmpty().contains("คุณบล็อก"))
        // the other side is not told that it was a block
        for (party in listOf("buyer", "creator")) {
            val s = stepOf(room(closedByThem, party), checking = null, skipsParcel = false)
            assertEquals(mine.title, s.title)
            assertFalse(s.text.orEmpty().contains("บล็อก"))
        }
        assertFalse(closedByThem.employerNext.mine)
        assertTrue(order("awaiting_payment").employerNext.mine)
    }

    @Test fun nobodyIsSentToAClosedChat() {
        val open = stepOf(room(order("disputed"), "buyer"), checking = null, skipsParcel = false)
        val shut = stepOf(room(order("disputed", closed), "buyer"), checking = null, skipsParcel = false)
        assertEquals("เงินยังพักไว้จนกว่าจะตัดสิน ส่งหลักฐานหรือเล่าเพิ่มในแชตของออเดอร์นี้ได้", open.text)
        assertEquals("เงินยังพักไว้จนกว่าจะตัดสิน", shut.text)
    }

    @Test fun wordsFollowTheHouseRules() {
        val words = Labels.reportReasons.values + Labels.reportTargets.values + Safety.blockDetails + Safety.RECEIVED
        for (w in words) assertFalse(w, w.any { it in "·—–" } || w.codePoints().anyMatch { it >= 0x1F000 })
    }
}
