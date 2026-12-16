package com.edity.app.make.images

/** the image studio's ready-made words, the website's own (`components/studio/AIImageStudio.tsx`) */
internal object ImageWords {
    class Starter(val label: String, val prompt: String, val style: String, val aspect: String)

    val starters = listOf(
        Starter("หยดเซรั่มบนกระจก", "ภาพโคลสอัพหยดเซรั่มใสบนแผ่นกระจกใส แสงแดดธรรมชาติส่องผ่าน มินิมอลโทนอุ่นคลีน", "editorial-photo", "3:4"),
        Starter("กุหลาบกับราสป์เบอร์รี (ไดคัท)", "ดอกกุหลาบชมพูอ่อนคู่กับผลราสป์เบอร์รีสด มีหยดน้ำเล็กน้อย ถ่ายสตูดิโอคมชัด", "product-cutout", "1:1"),
        Starter("โต๊ะเครื่องแป้งยามเช้า", "โต๊ะเครื่องแป้งไม้สีอ่อนข้างหน้าต่าง แสงเช้านุ่ม มีกระจกกลมและผ้าขนหนูสีครีม ไม่มีคน", "mood-scene", "9:16"),
        Starter("สติกเกอร์ฟองสบู่", "ก้อนเมฆสีขาวนุ่ม ๆ คู่กับฟองสบู่ใสและขวดแป้งสีพาสเทล ลายเส้นมินิมอลน่ารัก", "cute-sticker", "1:1"),
    )

    /** what people ask for most on a product photo or a picture already made */
    val edits = listOf(
        "ตัดพื้นหลังออก ให้เป็นพื้นขาวสะอาด",
        "เปลี่ยนพื้นหลังเป็นโต๊ะหินอ่อนสีขาว แสงธรรมชาติ",
        "ลบตัวหนังสือและของรกรอบ ๆ ออก",
        "ปรับแสงให้สว่างนุ่มขึ้น สีผิวเป็นธรรมชาติ",
    )

    class Shape(val key: String, val name: String, val hint: String)

    val shapes = listOf(
        Shape("1:1", "1:1 จัตุรัส", "วางกลางจอหรือมุมจอ"), Shape("3:4", "3:4 แนวตั้ง", "การ์ดแนวตั้ง Lemon8"),
        Shape("9:16", "9:16 เต็มจอ", "เต็มจอ TikTok และ Reels"), Shape("4:3", "4:3 แนวนอน", "ฉากกว้าง บรรยากาศ"),
    )

    /** the styles that come without a background */
    val cutouts = setOf("product-cutout", "cute-sticker", "3d-clean")
    val makers = mapOf("gemini" to "Gemini", "openai" to "OpenAI", "upload" to "รูปของคุณ", "library" to "คลังภาพฟรี")
    val engines = listOf(Triple("gemini", "Gemini", "เร็ว สมจริง ทำพื้นหลังโปร่งได้"), Triple("openai", "OpenAI", "รายละเอียดแน่น คุมองค์ประกอบได้ดี"))
}
