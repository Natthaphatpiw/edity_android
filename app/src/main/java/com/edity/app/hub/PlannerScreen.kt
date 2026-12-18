package com.edity.app.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.net.json
import com.edity.app.core.state.action
import com.edity.app.core.store.Store
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.LinkButton
import com.edity.app.design.Menu
import com.edity.app.design.MenuItem
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Segmented
import com.edity.app.design.Skeleton
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.employer.campaign.name
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.ChecklistTemplates
import com.edity.app.hub.planner.Day
import com.edity.app.hub.planner.DayCard
import com.edity.app.hub.planner.DrillSheet
import com.edity.app.hub.planner.MonthBar
import com.edity.app.hub.planner.MonthGrid
import com.edity.app.hub.planner.MonthKey
import com.edity.app.hub.planner.MonthMoney
import com.edity.app.hub.planner.NoDayCard
import com.edity.app.hub.planner.PlannerAddSheet
import com.edity.app.hub.planner.PlannerBoard
import com.edity.app.hub.planner.PlannerDrill
import com.edity.app.hub.planner.PlannerStore
import com.edity.app.hub.planner.PlannerSums
import com.edity.app.hub.planner.PlannerTable
import com.edity.app.hub.planner.PlannerUpcoming
import com.edity.app.hub.planner.WithEntries
import com.edity.app.hub.planner.day
import com.edity.app.hub.planner.dealLanes
import com.edity.app.hub.planner.entries
import com.edity.app.hub.planner.isNew
import com.edity.app.hub.planner.open
import com.edity.app.hub.planner.plannerCsv
import com.edity.app.hub.planner.plannerData
import com.edity.app.hub.planner.workLanes
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.share
import kotlinx.serialization.json.JsonObject

private enum class Way(val title: String) { Calendar("ปฏิทิน"), Board("บอร์ด"), Deals("ดีล"), Table("รายการ") }

private var savedWay by Store.text("planner.way", Way.Calendar.name)

/** the clips to make, the jobs taken and the money due: one list, looked at in four ways */
@Composable
fun PlannerScreen(route: HubRoute.Planner) = WithEntries {
    val nav = LocalNav.current
    val context = LocalContext.current
    val planner = plannerData()
    var way by rememberSaveable { mutableStateOf(Way.entries.firstOrNull { it.name == savedWay && route.date == null } ?: Way.Calendar) }
    var day by rememberSaveable { mutableStateOf(route.date?.take(10) ?: Day.today) }
    var month by rememberSaveable { mutableStateOf(Day.month(day)) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var drill by rememberSaveable { mutableStateOf<PlannerDrill?>(null) }
    var menu by remember { mutableStateOf(false) }
    val data = planner.data
    val sums = remember(data, month) { data?.let { PlannerSums(it, month) } }

    fun turn(to: String) {
        month = to
        if (Day.month(day) != to) day = if (to == Day.thisMonth) Day.today else "$to-01"
    }

    Page(
        "แพลนเนอร์",
        actions = {
            Box {
                RoundIconButton("เพิ่มเติม", { menu = true }, glyph = Glyph.MoreVertical, enabled = data != null)
                Menu(menu, { menu = false }, listOfNotNull(
                    MenuItem("เขียนสคริปต์ก่อนถ่าย", DuoIcon.Text) { nav.open(HubRoute.PlannerScript()) },
                    if (data == null || data.items.isEmpty() && data.orders.isEmpty()) null else MenuItem("ดาวน์โหลด CSV ${thDate("$month-01").substringAfter(' ')}", DuoIcon.Download) {
                        val file = plannerCsv(data, month)
                        if (file == null) Toasts.show("${Day.monthName(month)}ยังไม่มีรายการที่ลงวันไว้ จึงไม่มีอะไรให้ดาวน์โหลด") else context.share(file, "text/csv", file.name)
                    },
                ))
            }
        },
        onRefresh = planner::refresh,
        bottom = { PillButton("เพิ่มไอเดียหรืองาน", { adding = true }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = data != null) },
    ) {
        loaded(planner, { PlannerSkeleton() }) { d ->
            if (d.items.isEmpty()) item("blank") { BlankPlanner() }
            if (d.items.isEmpty() && d.orders.isEmpty()) return@loaded
            item("ways") { Segmented(Way.entries.map { it to it.title }, way, { way = it; savedWay = it.name }) }
            item("month") { MonthBar(month, ::turn) }
            when (way) {
                Way.Calendar -> {
                    item("grid") {
                        val days = remember(d) { d.entries().filter { it.date != null }.groupBy { it.date!! } }
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            MonthGrid(month, day, days, ::turn) { day = it; month = Day.month(it) }
                            MonthKey()
                            DayCard(day, days[day].orEmpty()) { nav.open(HubRoute.PlannerItem(date = day)) }
                        }
                    }
                    item("no day") { NoDayCard(d.items.filter { it.day == null }.sortedBy { it.createdAt }) }
                }
                Way.Board -> {
                    item("scope") { Scope("งานของ${Day.monthName(month)} และที่ยังไม่ลงวัน") }
                    item("board") { PlannerBoard(remember(d, month) { workLanes(d.items, month) }, deals = false) { i, step -> PlannerStore.change(i.id, "status" to step) } }
                }
                Way.Deals -> {
                    item("scope") { Scope("งานจ้างทุกเดือนที่ยังไม่จบ และที่จบใน${Day.monthName(month)}") }
                    item("deals") { PlannerBoard(remember(d, month) { dealLanes(d, month) }, deals = true) { i, step -> PlannerStore.change(i.id, "crmStage" to step) } }
                }
                Way.Table -> item("table") { PlannerTable(d, month) }
            }
            item("money") { sums?.let { MonthMoney(month, it) { which -> drill = which } } }
            val samples = d.items.filter { it.title.startsWith(Sample) && !it.isNew }
            if (samples.isNotEmpty()) item("samples") {
                Column(Modifier.padding(horizontal = 4.dp)) {
                    Text("มีรายการตัวอย่าง ${samples.size} รายการ และตัวเลขด้านบนนับรวมอยู่ด้วย", style = Type.Sm, color = Palette.Ink2)
                    LinkButton("ลบตัวอย่างออก", { PlannerStore.remove(nav, samples.map { it.id }) }, Modifier.offset(x = (-8).dp))
                }
            }
            item("upcoming") { PlannerUpcoming(d) }
        }
    }
    PlannerAddSheet(adding) { adding = false }
    if (sums != null) DrillSheet(drill, month, sums) { drill = null }
}

@Composable
private fun Scope(text: String) = Text(text, Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.N700)

@Composable
private fun PlannerSkeleton() = Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Skeleton(Modifier.fillMaxWidth().height(56.dp), Corner.pill)
    Skeleton(Modifier.fillMaxWidth().height(340.dp), Corner.card)
    Skeleton(Modifier.fillMaxWidth().height(180.dp), Corner.card)
}

private const val Sample = "ตัวอย่าง:"

/** nothing in it yet: what it is for, and three rows to look at */
@Composable
private fun BlankPlanner() {
    val seed = action("seed")
    EdityCard {
        CardHead("แพลนเนอร์ยังว่างอยู่")
        Text("ที่นี่เก็บคลิปที่คุณจะทำพร้อมขั้นตอนของแต่ละคลิป งานจ้างพร้อมวันส่ง และเงินที่ได้รับแล้วหรือยังรออยู่", Modifier.padding(top = 6.dp), color = Palette.Ink2)
        Text("กดปุ่มด้านล่างเพื่อจดไอเดียแรก หรือใส่ตัวอย่าง 3 รายการดูก่อนก็ได้ ลบออกได้ทุกเมื่อ", Modifier.padding(top = 6.dp), color = Palette.Ink2)
        seed.error?.let { Notice(it.message, Modifier.padding(top = 10.dp), NoticeTone.Bad) }
        PillButton(if (seed.busy) "กำลังใส่ตัวอย่าง" else "ลองใส่ตัวอย่างให้ดู", { seed.run { samples().forEach { PlannerStore.create(it) } } }, Modifier.padding(top = 14.dp), kind = ButtonKind.Line, busy = seed.busy)
    }
}

/** three rows that show what each kind looks like */
private fun samples(): List<JsonObject> {
    val today = Day.today
    return listOf(
        json("kind" to "content", "title" to "$Sample 5 ของใช้ที่ซื้อซ้ำ", "status" to "script", "date" to Day.add(today, 2), "platforms" to listOf("tiktok"), "notes" to "เปิดด้วยของที่ใช้หมดไวที่สุด"),
        json(
            "kind" to "job", "title" to "$Sample รีวิวเซรั่มให้แบรนด์", "status" to "shoot", "date" to Day.add(today, 5), "time" to "18:00", "platforms" to listOf("tiktok", "instagram"), "brand" to "แบรนด์ตัวอย่าง",
            "dealType" to "paid", "amount" to 3500, "pay" to "waiting", "checklist" to ChecklistTemplates[0].steps.mapIndexed { i, s -> mapOf("id" to "c_s$i", "text" to s, "done" to (i < 3)) },
        ),
        json("kind" to "income", "title" to "$Sample ค่าคอมมิชชันปักตะกร้า", "date" to today, "brand" to "ร้านตัวอย่าง", "dealType" to "affiliate", "amount" to 1200, "pay" to "paid"),
    )
}
