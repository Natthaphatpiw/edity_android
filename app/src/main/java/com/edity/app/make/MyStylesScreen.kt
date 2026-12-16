package com.edity.app.make

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.CreatorMemory
import com.edity.app.core.generated.StyleProfile
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.Page
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Toasts
import com.edity.app.design.kept
import com.edity.app.design.loaded
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.quietly
import com.edity.app.make.cut.sellsHere
import com.edity.app.make.styles.RenameStyle
import com.edity.app.make.styles.StyleCard
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.CallError

/** The styles kept from sample clips or taken from others: use one, rename, delete, or share */
@Composable
fun MyStylesScreen() {
    val nav = LocalNav.current
    val memory = resource("memory", on = "memory") { Api.get<CreatorMemory>("/v1/me/memory") }
    val change = action("change")
    var naming by remember { mutableStateOf<StyleProfile?>(null) }
    var leaving by remember { mutableStateOf<StyleProfile?>(null) }
    fun send(call: suspend () -> CreatorMemory, then: () -> Unit) = change.run {
        memory.data = call()
        then()
        quietly { CutDesk.loadMemory() }
    }

    Page("สไตล์ของฉัน", onRefresh = memory::refresh) {
        loaded(memory, skeleton = { EdityCard { SkeletonRows(4, height = 72.dp) } }) { m ->
            if (!m.enabled) item(key = "off") { Notice("ความจำปิดอยู่ Edity จะไม่ใช้สไตล์เหล่านี้ตอนตัดคลิป เปิดได้ที่ สิ่งที่ AI จำ", action = "สิ่งที่ AI จำเกี่ยวกับคุณ") { nav.open(AccountRoute.Memory) } }
            if (m.styles.isEmpty()) item(key = "none") {
                EdityCard {
                    EmptyState("ยังไม่มีสไตล์ที่บันทึกไว้", text = "ส่งคลิปต้นแบบใน ตัดคลิปด้วย AI แล้วกด “จำสไตล์นี้”", icon = DuoIcon.Sliders, action = "ไปที่สตูดิโอ") { nav.open(MakeRoute.Studio(reference = true)) }
                }
            }
            items(m.styles, key = { it.id }) { s ->
                StyleCard(
                    s, usable = m.enabled,
                    onUse = { nav.open(MakeRoute.Studio(reference = true, styleId = s.id)) },
                    onMain = { send({ Api.patch("/v1/me/memory/styles/${s.id}", json("isDefault" to true)) }) { Toasts.show("ตั้งเป็นสไตล์หลักแล้ว") } },
                    onRename = { naming = s }, onDelete = { leaving = s },
                )
            }
            item(key = "ways") {
                EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 4.dp)) {
                    ListRow("ดูสไตล์ของครีเอเตอร์คนอื่น", icon = DuoIcon.Layers, onClick = { nav.open(MakeRoute.Templates(styles = true)) })
                    if (m.styles.any { it.packId.isNullOrEmpty() }) {
                        Hairline()
                        ListRow(if (sellsHere) "แบ่งปันหรือขายสไตล์" else "แบ่งปันสไตล์", icon = DuoIcon.Send, onClick = { nav.open(MakeRoute.StyleShare()) })
                    }
                }
            }
        }
    }

    val one = kept(naming)
    if (one != null) RenameStyle(naming != null, one, change, { naming = null; change.error = null }) { name -> send({ Api.patch("/v1/me/memory/styles/${one.id}", json("name" to name)) }) { naming = null } }
    val gone = kept(leaving)
    AskDialog(leaving != null, { leaving = null }, "ลบสไตล์ ${gone?.name.orEmpty()}?", "ลบสไตล์", {
        val id = gone?.id ?: return@AskDialog
        send({ Api.delete("/v1/me/memory/styles/$id") }) { leaving = null }
    }, kind = ButtonKind.Delete, cancel = "เก็บไว้", busy = change.busy) { CallError(change.error) }
}
