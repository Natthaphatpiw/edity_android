package com.edity.app.hub

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.generated.PlannerStatuss
import com.edity.app.core.generated.ScriptData
import com.edity.app.core.net.asJson
import com.edity.app.core.net.json
import com.edity.app.core.upload.text
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Page
import com.edity.app.design.loaded
import com.edity.app.hub.planner.PlannerStore
import com.edity.app.hub.planner.ScriptPage
import com.edity.app.hub.planner.ScriptWish
import com.edity.app.hub.planner.ScriptWishPage
import com.edity.app.hub.planner.Teleprompter
import com.edity.app.hub.planner.open
import com.edity.app.hub.planner.plannerData
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.jsonSaver
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Before filming: three openings and a spoken script for one product, with risky claims marked and a safer wording one press away */
@Composable
fun PlannerScriptScreen(route: HubRoute.PlannerScript) {
    val planner = plannerData()
    val item = route.id?.let(PlannerStore::item)
    when {
        route.id == null -> ScriptStudio(null)
        item != null -> ScriptStudio(item)
        planner.data == null -> Page("สคริปต์", onRefresh = planner::refresh) { loaded(planner) { } }
        else -> Page("สคริปต์") { item { EdityCard { EmptyState("ไม่พบรายการนี้แล้ว", text = "อาจถูกลบไปแล้ว", icon = DuoIcon.Text) } } }
    }
}

@Composable
private fun ScriptStudio(item: PlannerItem?) {
    val nav = LocalNav.current
    val saved = item?.scriptData
    var wish by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(ScriptWish(saved?.product ?: item?.title.orEmpty().removePrefix("ตัวอย่าง:").trim(), item?.notes.orEmpty().take(600), goal = saved?.goal?.ifEmpty { null } ?: ScriptWish.Goals[0].first)) }
    var script by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(saved) }
    var writing by rememberSaveable { mutableStateOf(saved == null) }
    var kept by rememberSaveable { mutableStateOf(saved != null) }
    var reading by rememberSaveable { mutableStateOf(false) }
    val unsaved = script != null && !kept
    val leave = askBeforeLeaving(unsaved, "ปิดโดยไม่เก็บบทนี้ไหม", "ทิ้งบทที่แก้ไว้", "กลับไปที่บท")

    suspend fun store(s: ScriptData) {
        if (item != null) PlannerStore.patch(item.id, JsonObject(mapOf("scriptData" to s.asJson()) + if (item.status == PlannerStatuss.IDEA) mapOf("status" to JsonPrimitive(PlannerStatuss.SCRIPT)) else emptyMap()))
        else PlannerStore.create(json("kind" to "content", "title" to s.product.ifBlank { "สคริปต์ใหม่" }.take(120), "status" to "script", "scriptData" to s.asJson()))
        kept = true
    }

    val now = script
    if (writing || now == null) ScriptWishPage(wish, { wish = it }, back = if (now == null) null else ({ writing = false }), onBack = leave) {
        script = it
        kept = false
        writing = false
    } else ScriptPage(
        now, { script = it; kept = false }, leave, rewrite = { writing = true },
        saveLabel = if (kept) null else if (item != null) "เก็บไว้ในรายการนี้" else "เก็บเป็นไอเดีย", save = { store(now) }, read = { reading = true },
        cut = {
            if (item != null && !kept) store(now)
            nav.open(MakeRoute.Studio(plannerId = item?.id, note = now.forStudio()))
        },
    )
    if (reading && now != null) Teleprompter(now.spokenWords()) { reading = false }
}

/** the spoken words only, the chosen opening first */
private fun ScriptData.spokenWords() = (listOf(hooks.firstOrNull()?.text.orEmpty()) + lines.map { it.spoken }).filter { it.isNotBlank() }

/** the script as instructions for the studio */
private fun ScriptData.forStudio(): String {
    val shown = lines.mapNotNull { it.onScreenText?.ifBlank { null } }
    return listOfNotNull(
        "สินค้า: $product",
        goal.ifEmpty { null }?.let { "แนวคลิป: $it" },
        hooks.firstOrNull()?.let { "เปิดเรื่องด้วย: \"${it.text}\"" },
        "บทที่พูดในคลิป:\n" + lines.joinToString("\n") { "- ${it.section}: ${it.spoken}" },
        if (shown.isEmpty()) null else "ข้อความที่อยากให้ขึ้นจอ: ${shown.joinToString(", ")}",
    ).joinToString("\n").take(2400)
}
