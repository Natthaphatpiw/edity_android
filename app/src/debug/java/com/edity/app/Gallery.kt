package com.edity.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.edity.app.design.ChipRow
import com.edity.app.design.Page
import com.edity.app.gallery.controls
import com.edity.app.gallery.forms
import com.edity.app.gallery.icons
import com.edity.app.gallery.layers
import com.edity.app.gallery.services
import com.edity.app.gallery.states
import com.edity.app.gallery.surfaces
import com.edity.app.gallery.touches
import kotlinx.coroutines.delay

/** Every component of the design folder in its states, on the ground and inside a card. Look here before drawing a new one */
@Composable
fun Gallery() {
    var part by rememberSaveable { mutableStateOf("controls") }
    Page("ชิ้นส่วน", onRefresh = { delay(1200) }) {
        item { ChipRow(listOf("controls" to "ปุ่มและตัวเลือก", "forms" to "ฟอร์ม", "touches" to "ตอบสนองนิ้ว", "surfaces" to "การ์ดและรายการ", "states" to "สถานะ", "layers" to "แผ่นซ้อน", "icons" to "ไอคอน", "services" to "บัญชีและไฟล์"), part, { part = it }) }
        when (part) {
            "controls" -> controls()
            "forms" -> forms()
            "touches" -> touches()
            "surfaces" -> surfaces()
            "states" -> states()
            "layers" -> layers()
            "icons" -> icons()
            else -> services()
        }
    }
}
