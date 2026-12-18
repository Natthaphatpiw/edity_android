package com.edity.app.make.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.press
import com.edity.app.nav.EditorRoute
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.nav.MarketRoute
import com.edity.app.nav.Route

/** a place of the app behind an icon */
internal class Tool(val text: String, val icon: DuoIcon, val to: Route)

internal object Tools {
    private val reference = Tool("ตามต้นแบบ", DuoIcon.Reference, MakeRoute.Studio(reference = true))
    private val brief = Tool("ให้ Edity คิด⁠ให้", DuoIcon.Bolt, MakeRoute.Studio())
    private val editor = Tool("ตัดเอง", DuoIcon.Scissors, EditorRoute.Projects)
    private val images = Tool("สร้างภาพ", DuoIcon.Image, MakeRoute.Images)
    private val templates = Tool("เทมเพลต", DuoIcon.Templates, MakeRoute.Templates())
    private val planner = Tool("แพลนเนอร์", DuoIcon.Calendar, HubRoute.Planner())
    private val videos = Tool("คลังวิดีโอ", DuoIcon.Folder, HubRoute.Videos)

    val home = listOf(reference, brief, editor, images, templates, planner, videos, Tool("ดูทั้งหมด", DuoIcon.Grid, MakeRoute.Tools))

    val groups = listOf(
        "ตัดต่อ" to listOf(reference, brief, editor, templates, Tool("สร้างเทมเพลต", DuoIcon.Post, MakeRoute.TemplateNew), Tool("สไตล์ตัดต่อ", DuoIcon.Layers, MakeRoute.Templates(styles = true))),
        "ภาพ" to listOf(images),
        "จัดการงาน" to listOf(planner, videos, Tool("ผลงาน", DuoIcon.Star, HubRoute.Portfolio()), Tool("สถิติช่อง", DuoIcon.Stats, HubRoute.Channel), Tool("การเงินและภาษี", DuoIcon.Receipt, HubRoute.Finance)),
        "รับงาน" to listOf(Tool("หางาน", DuoIcon.Megaphone, MarketRoute.Work()), Tool("บริการของฉัน", DuoIcon.Deal, HubRoute.Services), Tool("มีเดียคิท", DuoIcon.Card, HubRoute.HubMediaKit)),
        "จ้างงาน" to listOf(Tool("จ้างครีเอเตอร์", DuoIcon.Users, MarketRoute.Work(hire = true)), Tool("พื้นที่นายจ้าง", DuoIcon.Store, EmployerRoute.EmployerHome), Tool("แคมเปญ", DuoIcon.Target, EmployerRoute.Campaigns)),
    )
}

/** four places in a row, with their words under them; two in a row when the words are large. A [wide] page has room for twice as many */
@Composable
internal fun ToolGrid(tools: List<Tool>, modifier: Modifier = Modifier, wide: Boolean = false) {
    val nav = LocalNav.current
    val large = LocalDensity.current.fontScale
    val across = if (wide) (if (large > 1.15f) 4 else 8) else if (large > 1.5f) 2 else 4
    Column(modifier) {
        tools.chunked(across).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { tool ->
                    Column(
                        Modifier.weight(1f).press(Corner.inner) { nav.open(tool.to) }.heightIn(min = 88.dp).padding(horizontal = 4.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Duo(tool.icon, size = 30.dp)
                        Text(tool.text, style = Type.Sm.copy(lineBreak = LineBreak.Heading), align = TextAlign.Center)
                    }
                }
                repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
