package com.edity.app.market.job

import com.edity.app.core.generated.JobPost
import com.edity.app.market.FeeTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OfferTest {
    private val paid = JobPost(dealType = "paid", budgetMin = 1500.0, budgetMax = 2500.0)

    @Test fun startsFromWhatTheBrandWrote() {
        assertEquals(1500.0, OfferWords.first(paid).price, 0.0)
        assertEquals(2500.0, OfferWords.first(paid.copy(budgetMin = 0.0)).price, 0.0)
        assertEquals(1800.0, OfferWords.first(paid.copy(fixedPrice = 1800.0)).price, 0.0)
        assertEquals(0.0, OfferWords.first(JobPost(dealType = "barter")).price, 0.0)
        assertEquals("", OfferWords.first(paid).message)
    }

    @Test fun onlyAPriceIsAskedFor() {
        assertNull(OfferWords(price = 100.0).wrong(paid))
        assertNotNull(OfferWords(price = 99.0).wrong(paid))
        assertNotNull(OfferWords(price = 0.0).wrong(paid))
        val swap = JobPost(dealType = "barter")
        assertNull(OfferWords(price = 0.0).wrong(swap))
        assertNotNull(OfferWords(price = 50.0).wrong(swap))
    }

    @Test fun takeHomeIsAfterTheFee() {
        val f = FeeTable(creatorPct = 10.0, creatorProPct = 5.0, editableHandoffCreatorThb = 150.0)
        assertEquals(900.0, f.takeHome(paid, 1000.0, pro = false), 0.0)
        assertEquals(950.0, f.takeHome(paid, 1000.0, pro = true), 0.0)
        assertEquals(1100.0, f.takeHome(paid.copy(editableHandoff = true), 1000.0, pro = true), 0.0)
        // the fee is rounded to whole baht, as on the server
        assertEquals(916.0, f.takeHome(paid, 1018.0, pro = false), 0.0)
    }
}
