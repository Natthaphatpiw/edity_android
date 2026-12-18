package com.edity.app.safety

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.Waiting
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.Api
import com.edity.app.core.state.PagedList
import com.edity.app.core.state.action
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.IconTile
import com.edity.app.design.LinkButton
import com.edity.app.design.Loaded
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.nav.LocalNav
import com.edity.app.nav.routeOf
import com.edity.app.shared.CallError
import com.edity.app.shared.Facts
import com.edity.app.shared.siteLink
import com.edity.app.core.generated.Notice as Told

private val Told.takenDown get() = kind == "takedown"
internal val Told.line: String
    get() {
        val name = Labels.reportTargets[target] ?: target
        // a name in Latin letters stands apart from the Thai around it
        val what = if (name.firstOrNull()?.let { it < '\u0080' } == true) " $name " else name
        return if (takenDown) "ทีม Edity นำ${what}ออก" else "ทีม Edity เอา${what}กลับมาแสดงแล้ว"
    }
internal val Told.why get() = reason?.takeIf { takenDown }?.let { Labels.reportReasons[it] ?: it }

/**
 * What the Edity team did to something this person posted, on top of both workspaces until they say they have read it.
 * It is asked for only while [Waiting] says that there is something: check that before making room for it.
 */
@Composable
fun Notices(modifier: Modifier = Modifier) {
    val left = Waiting.notices
    val list = pages("notices", key = Told::id, size = 5) { page<Told>(it, "/v1/me/notices") }
    // the number changed somewhere else: another one came, or some were read on the website
    LaunchedEffect(left) { if (list.data != null && list.total != left) list.restart() }
    LaunchedEffect(list.data) { if (list.data != null && !list.loading) Waiting.noticesLeft(list.total) }
    EdityCard(modifier.semantics { contentDescription = "ข่าวจากทีม Edity" }) {
        Loaded(list, skeleton = { SkeletonRows(1) }) { rows ->
            Column {
                rows.items.forEachIndexed { i, n -> key(n.id) { if (i > 0) Hairline(); Line(n, list, Modifier.padding(top = if (i == 0) 0.dp else 14.dp, bottom = if (i == rows.items.lastIndex) 0.dp else 14.dp)) } }
                if (list.next != null) PillButton(
                    if (list.stuck != null) "โหลดต่อไม่ได้ ลองใหม่" else "ดูอีก ${rows.total - rows.items.size} เรื่อง", list::more,
                    Modifier.padding(top = 8.dp), kind = ButtonKind.Quiet, busy = list.adding,
                )
            }
        }
    }
}

@Composable
private fun Line(n: Told, list: PagedList<Told, Unit>, modifier: Modifier) {
    val nav = LocalNav.current
    val read = action("read ${n.id}")
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        IconTile(DuoIcon.Shield)
        Column(Modifier.weight(1f)) {
            Column(Modifier.semantics(mergeDescendants = true) { }) {
                Text(n.line, style = Type.Base.medium)
                if (n.title.isNotEmpty()) Text(n.title, color = Palette.N700)
                Facts(n.why, thDate(n.at))
            }
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                PillButton("รับทราบ", {
                    read.run {
                        Api.post<Unit>("/v1/me/notices/${n.id}/read")
                        list.changeItems { all -> all.filter { it.id != n.id } }
                        Waiting.noticesLeft(list.total)
                        // the next ones, when all that were here are read
                        if (list.items.isEmpty() && list.total > 0) list.restart()
                    }
                }, kind = ButtonKind.Line, size = ButtonSize.Small, busy = read.busy)
                n.path?.let { routeOf(Uri.parse(siteLink(it))) }?.let { to -> LinkButton("เปิดดู", { nav.open(to) }) }
            }
            CallError(read.error, Modifier.padding(top = 8.dp))
        }
    }
}
