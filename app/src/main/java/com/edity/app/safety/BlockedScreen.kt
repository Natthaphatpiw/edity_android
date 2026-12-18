package com.edity.app.safety

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.BlockedPerson
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.shared.Facts

/** Who this person blocked, and letting them back in */
@Composable
fun BlockedScreen() {
    val list = resource("blocked", on = "blocks") { Safety.blocked() }
    val open = action("unblock")
    var opening by rememberSaveable { mutableStateOf<String?>(null) }
    fun unblock(p: BlockedPerson) {
        opening = p.id
        open.run {
            SafetyDesk.unblock(p.id, p.name)
            list.data = list.data?.filter { it.id != p.id }
        }
    }
    Page("คนที่บล็อกไว้", onRefresh = list::refresh) {
        item(key = "means") { Text(Safety.BLOCK_MEANS, Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.N700) }
        loaded(list) { all ->
            item(key = "list") {
                if (all.isEmpty()) EdityCard { EmptyState("ยังไม่ได้บล็อกใคร", text = "บล็อกได้จากเมนูจุดสามจุดบนโปรไฟล์ แชต ประกาศงาน และบริการ", icon = DuoIcon.User) }
                else EdityCard(padding = PaddingValues(horizontal = Space.card, vertical = 4.dp)) {
                    all.forEachIndexed { i, p ->
                        if (i > 0) Hairline()
                        PersonRow(p, busy = open.busy && opening == p.id) { unblock(p) }
                    }
                }
            }
        }
        open.error?.let { item(key = "error") { Notice(it.message, tone = NoticeTone.Bad) } }
    }
}

@Composable
private fun PersonRow(p: BlockedPerson, busy: Boolean, onUnblock: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Avatar(p.name, p.avatar, size = 44.dp)
    Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(p.name, style = Type.Base.medium, maxLines = 2)
        Facts(p.handle?.let { "@$it" }, "บล็อกเมื่อ ${thDate(p.at)}")
    }
    PillButton("เลิกบล็อก", onUnblock, Modifier.semantics { contentDescription = "เลิกบล็อก ${p.name}" }, kind = ButtonKind.Line, size = ButtonSize.Small, busy = busy)
}
