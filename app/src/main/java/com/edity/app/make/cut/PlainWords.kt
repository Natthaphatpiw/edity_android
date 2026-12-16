package com.edity.app.make.cut

private val Dna = Regex("""\(?\s*(?:ตาม\s*)?StyleDNA[^)\s]*\)?""", RegexOption.IGNORE_CASE)
private val Memory = Regex("CreatorMemory", RegexOption.IGNORE_CASE)
private val Gaps = Regex("""\s{2,}""")

/** keeps the AI's own names for things out of what people read */
internal fun plainWords(text: String) = text.replace(Dna, "ตามสไตล์คลิปตัวอย่าง").replace(Memory, "งานเดิมของคุณ").replace(Gaps, " ")

/** the AI's questions come with pictographs now and then; the app shows none */
internal fun withoutPictographs(text: String): String {
    val out = StringBuilder()
    text.codePoints().forEach { c -> if (!(c in 0x2300..0x2BFF || c in 0x1F000..0x1FAFF || c == 0xFE0F || c == 0x200D || c == 0x20E3)) out.appendCodePoint(c) }
    return out.toString().replace(Gaps, " ").trim()
}
