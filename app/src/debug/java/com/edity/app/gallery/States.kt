package com.edity.app.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.unit.dp
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.ErrorState
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.ProgressBar
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Spinner
import com.edity.app.design.Tick

fun LazyListScope.states() {
    item { EdityCard { SkeletonRows(3) } }
    item { EdityCard { EmptyState("ยังไม่มีคลิป", text = "คลิปที่ส่งออกแล้วเก็บไว้ที่นี่ได้ เปิดจากเครื่องไหนก็ได้", icon = DuoIcon.Folder, action = "เพิ่มคลิป") } }
    item { EdityCard { EmptyState("ยังไม่เคยให้ Edity ตัด", star = true) } }
    item { EdityCard { ErrorState("ต่ออินเทอร์เน็ตไม่ได้ ตรวจสัญญาณแล้วลองใหม่", {}) } }
    item {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Notice("จำไว้ว่าชอบซับขาวขอบดำ", action = "แก้", onAction = {})
            Notice("บันทึกแล้ว", tone = NoticeTone.Good)
            Notice("อีเมลหรือรหัสผ่านไม่ถูกต้อง", tone = NoticeTone.Bad)
            Notice("เหลือเวลาอีก 6 ชม.", tone = NoticeTone.Warn)
        }
    }
    item {
        EdityCard {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                ProgressBar(0.62f)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Spinner(); Tick(); Tick(done = false) }
            }
        }
    }
}
