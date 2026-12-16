package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.session.Session
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.LinkButton
import com.edity.app.design.ListRow
import com.edity.app.design.Palette
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.noticed
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.StartRoute

/** what Edity remembers about this person, and whether this cut may use it */
@Composable
internal fun MemoryPart() {
    val nav = LocalNav.current
    if (!Session.signedIn) {
        ListRow(
            "ให้ Edity จำสไตล์ของคุณ", sub = "เข้าสู่ระบบแล้ว Edity จะจำสไตล์จากคลิปตัวอย่างและสิ่งที่คุณขอแก้ไว้ ครั้งหน้าไม่ต้องส่งคลิปตัวอย่างซ้ำ",
            icon = DuoIcon.User, onClick = { nav.open(StartRoute.SignIn()) },
        )
        return
    }
    val memory = CutDesk.memory ?: return
    val known = (memory.notes + memory.noticed).take(3)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (memory.enabled && known.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Edity จำได้ว่าคุณ", Modifier.weight(1f), style = Type.Base.medium)
                LinkButton("ดูสิ่งที่จำไว้", { nav.open(AccountRoute.Memory) })
            }
            known.forEach { Text(it, Modifier.fillMaxWidth().background(Palette.SkyTint, Corner.tile).padding(horizontal = 14.dp, vertical = 11.dp), style = Type.Sm) }
        }
        SwitchRow(
            "ใช้ความจำของฉันกับคลิปนี้", memory.enabled, CutDesk::useMemory,
            sub = if (memory.enabled) "Edity ตัดตามสไตล์และกฎที่จำไว้ แล้วจดสิ่งที่คุณขอแก้ไว้ใช้ครั้งหน้า" else "ปิดอยู่ Edity จะตัดเหมือนเพิ่งรู้จักคุณ ไม่อ่านและไม่จดอะไรเพิ่ม ของเดิมที่จำไว้ยังอยู่ เปิดกลับมาใช้ได้ทุกเมื่อ",
        )
    }
}
