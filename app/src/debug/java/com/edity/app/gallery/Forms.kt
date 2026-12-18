package com.edity.app.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.design.CheckRow
import com.edity.app.design.CodeField
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.Hairline
import com.edity.app.design.OptionCard
import com.edity.app.design.SearchField
import com.edity.app.design.Slider
import com.edity.app.design.StepperRow
import com.edity.app.design.SwitchRow
import com.edity.app.design.TextArea

fun LazyListScope.forms() {
    item { Search() }
    item { EdityCard { Fields() } }
    item { Fields() }
    item { EdityCard { Choices() } }
}

@Composable
private fun Search() {
    var q by rememberSaveable { mutableStateOf("") }
    SearchField(q, { q = it }, placeholder = "ค้นหางานหรือแบรนด์")
}

@Composable
private fun Fields() = Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    var name by rememberSaveable { mutableStateOf("ที่นี้ กู้ ปั่น ญี่ปุ่น") }
    var price by rememberSaveable { mutableStateOf("3500") }
    var code by rememberSaveable { mutableStateOf("123") }
    var text by rememberSaveable { mutableStateOf("") }
    EdityTextField(name, { name = it }, label = "ชื่อที่แสดง", help = "คนอื่นเห็นชื่อนี้ในโปรไฟล์")
    EdityTextField(price, { price = it }, label = "ราคา", keyboard = KeyboardType.Number, prefix = "฿", suffix = "ต่อคลิป")
    EdityTextField("", {}, label = "อีเมล", placeholder = "you@example.com", error = "อีเมลดูไม่ถูกต้อง")
    EdityTextField("secret", {}, label = "รหัสผ่าน", keyboard = KeyboardType.Password)
    EdityTextField("แก้ไม่ได้", {}, label = "ปิดอยู่", enabled = false)
    TextArea(text, { text = it }, label = "รายละเอียด", placeholder = "เล่าว่าอยากได้คลิปแบบไหน", maxLength = 300)
    CodeField(code, { code = it }, label = "รหัส 6 หลักจากอีเมล")
}

@Composable
private fun Choices() = Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    var on by rememberSaveable { mutableStateOf(true) }
    var tier by rememberSaveable { mutableStateOf("pro") }
    var size by rememberSaveable { mutableFloatStateOf(40f) }
    var n by rememberSaveable { mutableIntStateOf(2) }
    SwitchRow("เปิดรับงาน", on, { on = it }, sub = "แบรนด์จะเห็นคุณในหน้าจ้างครีเอเตอร์")
    Hairline()
    SwitchRow("ปิดไว้", false, {}, enabled = false)
    CheckRow("ส่งสินค้าให้ครีเอเตอร์", on, { on = it })
    OptionCard("Pro", tier == "pro", { tier = "pro" }, text = "คิดละเอียดกว่า เหมาะกับคลิปขายของ", foot = "ราว 30 เครดิตต่อคลิป")
    OptionCard("Lite", tier == "lite", { tier = "lite" }, text = "เร็วและประหยัด", foot = "ราว 8 เครดิตต่อคลิป")
    Slider(size, { size = it }, "ขนาด", valueText = "${size.toInt()}%")
    Slider(20f, {}, "ปิดอยู่", enabled = false)
    StepperRow("จำนวนคลิป", n, { n = it }, 1..30, "คลิป", help = "กดค้างเพื่อให้ตัวเลขวิ่งต่อเอง")
}
