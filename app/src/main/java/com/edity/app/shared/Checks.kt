package com.edity.app.shared

/** what is wrong with a text in words, or null. `EdityTextField(check = …)` decides when it is said */
typealias Check = (String) -> String?

/**
 * One rule and one wording wherever the same thing is typed, the same as the website's `lib/util/checks.ts`.
 * An empty field passes; [needed] is for one that must be filled in.
 */
object Checks {
    const val EMPTY = "กรอกช่องนี้ก่อน"

    val filled: Check = { if (it.isBlank()) EMPTY else null }
    val email = about("อีเมลยังไม่ครบ เช่น name@gmail.com") { Email.matches(it) }
    /** Thai numbers: 9 or 10 digits from 0, or the same after +66 */
    val phone = about("เบอร์โทรต้องมี 9 ถึง 10 หลัก ขึ้นต้นด้วย 0") { Phone.matches(it.replace(Gaps, "")) }
    val link = about("ลิงก์ต้องขึ้นต้นด้วย https://") { it.isSecureLink }
    /** an address typed without https://, where that is added later */
    val site = about("ใส่ลิงก์เต็ม เช่น shopee.co.th/ชื่อร้าน") { Site.matches(it) }
    val newPassword: Check = { v ->
        when {
            v.isEmpty() -> EMPTY
            v.length < 8 -> "ต้องยาวอย่างน้อย 8 ตัวอักษร"
            v.length > 128 -> "ยาวได้ไม่เกิน 128 ตัวอักษร"
            else -> null
        }
    }

    /** says how much is still to be written, so that the number falls while typing */
    fun atLeast(n: Int): Check = { v ->
        val now = v.trim().length
        if (now >= n) null else if (now == 0) "เขียนอย่างน้อย $n ตัวอักษร" else "สั้นไป เขียนอีก ${n - now} ตัวอักษร"
    }

    private fun about(say: String, ok: (String) -> Boolean): Check = { v -> if (v.isBlank() || ok(v.trim())) null else say }

    private val Email = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}")
    private val Phone = Regex("0\\d{8,9}|\\+?66\\d{8,9}")
    private val Gaps = Regex("[\\s-]")
    private val Site = Regex("(?i)(https?://)?[^\\s<>\"'/]+\\.[^\\s<>\"']{2,}")
}

/** a whole web address that opens safely */
internal val String.isSecureLink get() = Secure.matches(trim())
private val Secure = Regex("(?i)https://\\S+\\.\\S+")

/** the same check for a field that may not stay empty */
fun Check.needed(say: String = Checks.EMPTY): Check = { if (it.isBlank()) say else this(it) }
