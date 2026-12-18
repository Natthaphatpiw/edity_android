package com.edity.app

import com.edity.app.core.Waiting
import com.edity.app.core.generated.ClipTemplate
import com.edity.app.core.generated.CreatorService
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Notice
import com.edity.app.core.generated.Order
import com.edity.app.core.generated.OrderMessage
import com.edity.app.core.generated.OrderReview
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.generated.StylePack
import com.edity.app.core.generated.TemplateAuthor
import com.edity.app.core.generated.WaitingCounts
import com.edity.app.core.net.AppJson
import com.edity.app.core.net.asJson
import com.edity.app.core.net.json
import com.edity.app.make.templates.byEdity
import com.edity.app.make.templates.sample
import com.edity.app.market.isOpen
import com.edity.app.market.order.OrderAct
import com.edity.app.market.order.OrderSheet
import com.edity.app.market.order.OrderView
import com.edity.app.market.order.creatorNext
import com.edity.app.market.order.employerNext
import com.edity.app.market.order.stepOf
import com.edity.app.safety.OtherPerson
import com.edity.app.safety.REMOVED
import com.edity.app.safety.Reportable
import com.edity.app.safety.Safety
import com.edity.app.safety.blockable
import com.edity.app.safety.chats
import com.edity.app.safety.closed
import com.edity.app.safety.line
import com.edity.app.safety.removed
import com.edity.app.safety.stuck
import com.edity.app.safety.stuckText
import com.edity.app.safety.them
import com.edity.app.safety.why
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
        assertEquals(listOf("user", "message", "job", "service", "review", "template", "style_pack"), Labels.reportTargets.keys.toList())
        assertEquals(listOf("scam", "harassment", "sexual", "danger", "fake", "copyright", "spam", "other"), Labels.reportReasons.keys.toList())
        assertEquals(listOf("รายงานผู้ใช้", "รายงานข้อความ", "รายงานประกาศงาน", "รายงานบริการ", "รายงานรีวิว", "รายงานเทมเพลต", "รายงาน Style Pack"), Labels.reportTargets.keys.map { Reportable(it, "x", "x").title })
    }

    @Test fun aNoticeSaysWhatHappenedAndWhy() {
        fun notice(kind: String, target: String, reason: String? = null) = Notice(id = "n", at = "2026-12-18T09:00:00.000Z", kind = kind, target = target, title = "x", reason = reason)
        assertEquals("ทีม Edity นำประกาศงานออก", notice("takedown", "job", "spam").line)
        assertEquals("สแปม หรือโพสต์ซ้ำ ๆ", notice("takedown", "job", "spam").why)
        // a name in Latin letters stands apart from the Thai around it
        assertEquals("ทีม Edity นำ Style Pack ออก", notice("takedown", "style_pack").line)
        assertNull(notice("takedown", "style_pack").why)
        assertEquals("ทีม Edity เอาเทมเพลตกลับมาแสดงแล้ว", notice("restore", "template", "spam").line)
        assertNull(notice("restore", "template", "spam").why)
    }

    @Test fun theBellCountsTheNotices() {
        Waiting.clear()
        Waiting.noticesLeft(3)
        assertNull(Waiting.total)
        Waiting.take(AppJson.decodeFromString<WaitingCounts>("""{"hub":1,"employer":5,"employerOrders":2,"employerOffers":3,"invites":0,"inquiries":0,"notices":2}"""))
        assertEquals(listOf(8, 2, 3), listOf(Waiting.total, Waiting.notices, Waiting.orders))
        Waiting.noticesLeft(1)
        assertEquals(7, Waiting.total)
        Waiting.clear()
        assertNull(Waiting.total)
    }

    @Test fun whatWasTakenDownSaysSo() {
        assertTrue(AppJson.decodeFromString<ClipTemplate>("""{"id":"t","status":"published","removedAt":"2026-12-18T09:00:00.000Z"}""").removed)
        assertFalse(AppJson.decodeFromString<StylePack>("""{"id":"p"}""").removed)
        assertTrue(Labels.removedNotes["template"]!!.startsWith("ทีม Edity นำเทมเพลตนี้ออกแล้ว"))
        assertTrue(Labels.removedNotes["style_pack"]!!.startsWith("ทีม Edity นำ Style Pack นี้ออกแล้ว"))
    }

    /** "ตัวอย่าง" stands for what Edity made under a sample name, never for what a person published */
    @Test fun onlyTemplatesOfSampleCreatorsAreSamples() {
        fun by(source: String, id: String, handle: String) = ClipTemplate(source = source, author = TemplateAuthor(id = id, name = "x", handle = handle))
        assertEquals(listOf(true, false, false, false), listOf(by("community", "cr_beam", "beam.travels"), by("community", "usr_1", "mint.review"), by("ai", "usr_1", "mint.review"), by("edity", "usr_edity", "edity")).map { it.sample })
        assertEquals(listOf(false, true), listOf(by("ai", "usr_1", "mint.review"), by("edity", "usr_edity", "edity")).map { it.byEdity })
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

    // what an admin took down

    private val gone = """"removedAt":"2026-12-18T05:00:00.000Z""""

    @Test fun onlyWhatHasATimeIsTakenDown() {
        assertTrue(AppJson.decodeFromString<OrderMessage>("""{"id":"m1","from":"buyer","text":"x",$gone}""").removed)
        assertTrue(AppJson.decodeFromString<OrderReview>("""{"id":"r1",$gone}""").removed)
        assertTrue(AppJson.decodeFromString<ServiceCard>("""{"id":"s1",$gone}""").removed)
        assertTrue(AppJson.decodeFromString<CreatorService>("""{"id":"s1",$gone}""").removed)
        // an answer from before the field, and one that was put back
        assertFalse(AppJson.decodeFromString<CreatorService>("""{"id":"s1"}""").removed)
        assertFalse(AppJson.decodeFromString<OrderMessage>("""{"id":"m1","removedAt":null}""").removed)
    }

    @Test fun aPostTakenDownIsNotOpen() {
        assertTrue(AppJson.decodeFromString<JobPost>("""{"id":"j1","status":"open"}""").isOpen)
        assertFalse(AppJson.decodeFromString<JobPost>("""{"id":"j1","status":"open",$gone}""").isOpen)
    }

    @Test fun anOrderWhoseSourceWentCanOnlyBeCalledOff() {
        val from = mapOf("service" to ("serviceId" to "บริการ"), "job" to ("jobId" to "ประกาศงาน"))
        for ((what, it) in from) for (party in listOf("buyer", "creator")) {
            val (field, word) = it
            val o = order("awaiting_payment", ""","$field":"x1","sourceRemoved":true""")
            val s = stepOf(room(o, party), checking = null, skipsParcel = false)
            assertEquals("ออเดอร์นี้ไปต่อไม่ได้", s.title)
            assertTrue(s.text.orEmpty().contains("ทีม Edity นำ${word}ของออเดอร์นี้ออก"))
            assertNull(s.main)
            assertEquals(listOf(OrderAct.Open(OrderSheet.Cancel)), s.links.map { it.act })
            assertEquals(Labels.sourceRemoved[what], o.employerNext.text)
            assertEquals(Labels.sourceRemoved[what], o.creatorNext.text)
            assertFalse(o.employerNext.mine)
            // the chat itself is open
            assertFalse(o.closed)
        }
        // paid work goes on as it was
        val paid = order("in_progress", ""","serviceId":"s1"""")
        assertFalse(paid.stuck)
        assertNull(paid.stuckText)
    }

    @Test fun theBuyerSeesTheirReviewWasTakenDown() {
        fun step(more: String) = stepOf(room(order("completed", ""","review":{"id":"r1","rating":1,"text":"แย่"$more}"""), "buyer"), checking = null, skipsParcel = false)
        assertNull(step("").removed)
        assertEquals("review", step(",$gone").removed)
        assertNull(step(",$gone").main)
    }

    @Test fun wordsFollowTheHouseRules() {
        val words = Labels.reportReasons.values + Labels.reportTargets.values + Safety.blockDetails + Safety.RECEIVED + REMOVED + Labels.removedNotes.values + Labels.sourceRemoved.values
        for (w in words) assertFalse(w, w.any { it in "·—–" } || w.codePoints().anyMatch { it >= 0x1F000 })
    }
}
