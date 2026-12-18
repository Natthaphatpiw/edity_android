package com.edity.app.shared

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ChecksTest {
    private fun Check.takes(vararg all: String) = all.forEach { assertNull(it, this(it)) }
    private fun Check.refuses(vararg all: String) = all.forEach { assertNotNull(it, this(it)) }

    @Test fun anAddressAPhoneAndALinkMustBeWhole() {
        Checks.email.takes("", "mint@example.com", " mint.s@mail.example.co.th ")
        Checks.email.refuses("mint", "mint@", "mint@example", "mi nt@example.com")
        Checks.phone.takes("", "0812345678", "081-234-5678", "02 123 4567", "+66812345678")
        Checks.phone.refuses("12345", "8123456789", "08123456789012")
        Checks.link.takes("", "https://www.tiktok.com/@edity")
        Checks.link.refuses("tiktok.com/@edity", "http://example.com", "https://")
        Checks.site.takes("", "shopee.co.th/glow", "https://glow.example.com")
        Checks.site.refuses("glow", "my shop")
    }

    @Test fun anEmptyFieldIsWrongOnlyWhereItIsNeeded() {
        assertNull(Checks.email(""))
        assertEquals(Checks.EMPTY, Checks.email.needed()(" "))
        assertEquals("ใส่อีเมล", Checks.email.needed("ใส่อีเมล")(""))
    }

    @Test fun theNumberFallsWhileTyping() {
        val title = Checks.atLeast(8)
        assertEquals("เขียนอย่างน้อย 8 ตัวอักษร", title("  "))
        assertEquals("สั้นไป เขียนอีก 5 ตัวอักษร", title("ลิป "))
        assertNull(title("รีวิวลิป 1 คลิป"))
    }

    @Test fun aNewPasswordHasALength() {
        assertEquals(Checks.EMPTY, Checks.newPassword(""))
        assertNotNull(Checks.newPassword("seven77"))
        assertNull(Checks.newPassword("eight888"))
        assertNotNull(Checks.newPassword("x".repeat(129)))
    }

    /** the answers of the website's own function (evaluatePasswordStrength, at least 8 letters) for the same words */
    @Test fun aPasswordGetsTheSameLevelAsOnTheWebsite() {
        val web = mapOf(
            "" to 0, "a" to 1, "1234567" to 1, "aaaaaaaa" to 1, "password" to 1, "abcd1234" to 1, "12345678" to 1, "qwerty123" to 1, "Password1" to 2, "kitty-cat" to 1,
            "Summer2026" to 2, "Summer2026!" to 3, "correct horse battery" to 3, "ไอเดียดีๆเยอะมาก" to 3, "Aa1!Aa1!Aa1!" to 4, "zxcvbnm987" to 1, "aB3\$kdPq9wLm2x" to 4,
            "4321dcba" to 1, "poiuyt55" to 1, "TikTok_creator_2026" to 4,
        )
        assertEquals(web, web.keys.associateWith(::passwordStrength))
    }
}
