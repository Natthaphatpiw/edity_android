package com.edity.app.market.job

import com.edity.app.core.generated.EmployerProfile
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.JobTextDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JobFormTest {
    private val typed = JobForm(title = "หัวข้อเดิม", body = "ข้อความเดิม", budgetMin = 500.0, budgetMax = 900.0, followerMin = 1000.0, due = dayFromNow(14), platforms = listOf("instagram"), category = "food")

    @Test fun anOldPostFillsOnlyWhatItSays() {
        val f = typed.with(JobTextDraft(title = "หารีวิวเซรั่ม", body = "ลง TikTok 3 คน", platforms = listOf("tiktok"), budgetMax = 2000.0, creatorsWanted = 3.0, due = dayFromNow(5)))
        assertEquals("หารีวิวเซรั่ม", f.title)
        assertEquals(listOf("tiktok"), f.platforms)
        assertEquals(2000.0, f.budgetMax, 0.0)
        assertEquals(3.0, f.creatorsWanted, 0.0)
        assertEquals(dayFromNow(5), f.due)
        // not in the post, so as it was
        assertEquals(500.0, f.budgetMin, 0.0)
        assertEquals(1000.0, f.followerMin, 0.0)
        assertEquals("food", f.category)
        assertEquals("คลิปแนวตั้ง 1 คลิป", f.deliverableLines)
        assertEquals("organic", f.goal)
    }

    @Test fun anEmptyAnswerTakesNothingAway() = assertEquals(typed, typed.with(JobTextDraft()))

    @Test fun aDayThatHasPassedIsNotTaken() = assertEquals(typed.due, typed.with(JobTextDraft(due = dayFromNow(-3))).due)

    @Test fun howItPaysDecidesTheKindOfWork() {
        assertEquals("affiliate", typed.with(JobTextDraft(dealType = "affiliate")).goal)
        val swap = typed.with(JobTextDraft(dealType = "barter", sendsProduct = false))
        assertEquals("barter", swap.goal)
        assertTrue(swap.sendsProduct)
        assertEquals("retainer", typed.with(JobTextDraft(dealType = "retainer")).dealType)
        assertEquals("ugc_ads", typed.copy(goal = "ugc_ads").with(JobTextDraft(dealType = "paid")).goal)
    }

    @Test fun wordsTooLongForTheFieldsAreCut() {
        val f = typed.with(JobTextDraft(title = "ก".repeat(300), body = "ข".repeat(4000)))
        assertEquals(JobForm.MaxTitle, f.title.length)
        assertEquals(JobForm.MaxBody, f.body.length)
    }

    @Test fun chipsSayWhatIsThere() {
        val none = JobForm(platforms = emptyList(), due = null)
        assertEquals(listOf("ยังไม่ได้ใส่", "รีวิวลงช่องครีเอเตอร์", "ยังไม่ได้ใส่", "1 คน", "ยังไม่ได้เลือก", "ยังไม่ได้เลือก", "ไม่กำหนด"), JobPart.entries.map(none::words))
        assertEquals("฿1,500 ถึง ฿2,000", JobForm(budgetMin = 1500.0, budgetMax = 2000.0).words(JobPart.Budget))
        assertEquals("฿1,500", JobForm(budgetMin = 1500.0).words(JobPart.Budget))
        assertEquals("TikTok, Instagram", JobForm(platforms = listOf("tiktok", "instagram")).words(JobPart.Platforms))
        assertEquals("10K ขึ้นไป", JobForm(followerMin = 10_000.0).words(JobPart.Followers))
    }

    @Test fun thePreviewStandsInForWhatIsMissing() {
        val p = JobForm().preview(null)
        assertEquals(listOf("ชื่อร้านหรือแบรนด์", "หัวข้อประกาศ", "รายละเอียดที่คุณเขียนจะขึ้นตรงนี้"), listOf(p.brandName, p.title, p.body))
        val shop = EmployerProfile(id = "emp", name = "Glow Lab", logo = "/logo.jpg", verified = true)
        val q = typed.copy(pictures = listOf(PostPicture("a", "content://1", "a.jpg"))).preview(shop)
        assertEquals("Glow Lab", q.employer?.name)
        assertEquals(listOf("content://1"), q.images)
    }

    @Test fun anOldJobFillsANewFormWithItsPictures() {
        val f = JobForm.from(JobPost(title = "งานเดิม", images = listOf("https://a/1.jpg", "https://a/2.jpg"), due = "2020-01-01", dealType = "retainer"))
        assertEquals(listOf("https://a/1.jpg", "https://a/2.jpg"), f.pictures.map { it.url })
        assertNull(f.pictures.firstOrNull { it.error != null })
        assertEquals(dayFromNow(14), f.due)
        assertTrue(f.monthly)
    }
}
