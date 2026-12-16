package com.edity.app.make.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.StyleDNA
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CheckRow
import com.edity.app.design.Glyph
import com.edity.app.design.Heading
import com.edity.app.design.Icon
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.highlights
import com.edity.app.make.cut.plainWords
import com.edity.app.make.cut.wire
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.CallError
import kotlinx.serialization.json.JsonElement

/** keeps the style that was just read, so the next cut needs no reference clip */
@Composable
internal fun KeepStyle(dna: StyleDNA, source: String, remembered: Boolean) {
    val nav = LocalNav.current
    val save = action("keep-style")
    var done by rememberSaveable { mutableStateOf(remembered) }
    var main by rememberSaveable { mutableStateOf(true) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Heading("สไตล์ที่ Edity อ่านจากคลิปของคุณ", style = Type.Lg.semibold)
            Text(plainWords(dna.summary), style = Type.Sm, color = Palette.Ink2)
        }
        StyleLines(null, dna.highlights)
        if (done) ListRow("Edity จำสไตล์นี้แล้ว", sub = "ดูสไตล์ที่จำไว้", media = { Icon(Glyph.Check, tint = Palette.Good, weight = 3f) }, onClick = { nav.open(MakeRoute.MyStyles) })
        else {
            CheckRow("ใช้เป็นสไตล์หลักเวลาไม่ได้ส่งคลิปตัวอย่าง", main, { main = it })
            if (save.error?.needsPlan == true) Notice("แผนฟรีจำได้ 1 สไตล์ และใช้ไปแล้ว", tone = NoticeTone.Warn, action = "ลบสไตล์เดิม") { nav.open(MakeRoute.MyStyles) }
            else CallError(save.error)
            PillButton(if (save.busy) "กำลังบันทึก" else "จำสไตล์นี้ไว้ใช้ครั้งหน้า", {
                save.run {
                    Api.post<JsonElement>("/v1/me/memory/styles", json("dna" to dna.wire(), "sourceName" to source, "makeDefault" to main))
                    done = true
                    Changes.tell("memory")
                    CutDesk.loadMemory()
                }
            }, kind = ButtonKind.Sky, busy = save.busy)
            if (save.error?.needsPlan == true) PillButton("ดูแพ็กเกจ Pro", { nav.open(HubRoute.HubPlan) }, kind = ButtonKind.Line, size = ButtonSize.Small)
        }
    }
}
