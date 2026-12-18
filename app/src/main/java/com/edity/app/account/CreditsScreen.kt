package com.edity.app.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.number
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CreditEntry
import com.edity.app.core.generated.CreditSummary
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.page
import com.edity.app.core.state.pages
import com.edity.app.core.state.resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Loaded
import com.edity.app.design.MoreRows
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.market.work.CardSkeletons
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import kotlin.math.abs

private const val FirstEntries = 8

/** The credits that are left, what work costs, and where they went */
@Composable
fun CreditsScreen() {
    val summary = resource("credits", on = "credits") { Api.get<CreditSummary>("/v1/credits") }
    val history = pages("history", key = CreditEntry::id, on = "credits") { page<CreditEntry>(it, "/v1/credits/history") }
    var all by rememberSaveable { mutableStateOf(false) }
    Page("เครดิต", onRefresh = { summary.refresh(); history.refresh(); try { Session.refresh() } catch (_: ApiException) { } }) {
        loaded(summary, skeleton = { CardSkeletons(190.dp) }) { s ->
            item(key = "balance") { Balance(s) }
            item(key = "prices") { CreditPrices(s) }
            item(key = "history") {
                EdityCard {
                    CardHead(if (history.total > 0) "ประวัติการใช้ ${number(history.total.toDouble())}" else "ประวัติการใช้", Modifier.padding(bottom = 4.dp))
                    Loaded(history, skeleton = { SkeletonRows(4) }) { (rows, total) ->
                        Entries(rows, total, all) { all = true }
                        if (all) MoreRows(history)
                    }
                }
            }
        }
    }
}

@Composable
private fun Balance(s: CreditSummary) {
    val nav = LocalNav.current
    val sells = AppConfig.now.features.digitalSales
    val left = s.credits.toInt()
    val clips = if (s.typical.clip > 0 && left > 0) (s.credits / s.typical.clip).toInt() else 0
    val trial = s.status == "trial"
    SkyCard {
        Text(if (trial) "เครดิต" else "เครดิตคงเหลือ", style = Type.Base.medium, color = Palette.N700)
        if (trial) Text("ทดลองใช้ฟรี", style = Type.Xl3) else NumberText(number(s.credits), style = Type.Xl3, color = if (left <= 0) Palette.Bad else Palette.Ink)
        Text(
            when {
                trial -> "บัญชีนี้ใช้ AI ได้โดยไม่หักเครดิต ประวัติบนหน้านี้บอกว่าแต่ละงานจะใช้กี่เครดิตถ้าคิดตามปกติ"
                s.status == "suspended" -> "บัญชีนี้ถูกพักการใช้ AI ไว้ ติดต่อทีม Edity เพื่อเปิดใช้อีกครั้ง"
                left <= 0 -> if (sells) "เครดิตหมดแล้ว เติมเครดิตเพื่อให้ AI ทำงานต่อ" else "เครดิตหมดแล้ว"
                clips > 0 -> "พอให้ AI ตัดคลิปได้อีกราว $clips คลิป"
                else -> "เหลือพอสำหรับงานเล็ก เช่น ขอแก้คลิปหรือทำรูปประกอบ"
            },
            Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.N700,
        )
        if (trial) return@SkyCard
        if (s.status == "suspended") PillButton("ติดต่อทีม Edity", { nav.open(AccountRoute.Support) }, Modifier.padding(top = 16.dp).fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        else if (sells) PillButton("เติมเครดิต", { nav.open(MarketRoute.Checkout("credits")) }, Modifier.padding(top = 16.dp).fillMaxWidth(), size = ButtonSize.Large)
    }
}

/** about how many credits each kind of work takes */
@Composable
private fun CreditPrices(s: CreditSummary) {
    EdityCard {
        CardHead("งานหนึ่งใช้กี่เครดิต", sub = "เครดิตใช้เฉพาะตอนให้ AI ทำงาน คิดตามงานที่ทำสำเร็จ งานที่ไม่สำเร็จไม่คิด ตัดต่อเองใน Editor และเทมเพลตฟรีไม่ใช้เครดิต")
        Column(Modifier.padding(vertical = 10.dp)) { prices(s).forEach { (work, n) -> PairRow(work, "ราว $n") } }
        Text("ตัวเลขเป็นค่าโดยประมาณ คลิปยาวหรือคำสั่งละเอียดใช้มากกว่านี้ งานที่เริ่มแล้วจะทำจนจบแม้เครดิตจะหมดระหว่างทาง", style = Type.Sm, color = Palette.Ink2)
    }
}

private fun prices(s: CreditSummary): List<Pair<String, String>> {
    val t = s.typical
    val best = t.tiers?.get("pro")
    val fair = t.tiers?.get("balanced")
    val off = s.proDiscountPct ?: 0.0
    val cut = if (best != null && fair != null) listOf(
        (if (Session.user?.plan == "pro" && off > 0) "ตัดคลิป โหมดละเอียด (ลด ${off.whole}%)" else "ตัดคลิป โหมดละเอียด") to number(best.clip),
        "ตัดคลิป โหมดสมดุล" to number(fair.clip),
        "ตัดตามคลิปต้นแบบ ละเอียด / สมดุล" to "${number(best.clipWithReference)} / ${number(fair.clipWithReference)}",
    ) else listOf("ให้ AI ตัดคลิปหนึ่งคลิป" to number(t.clip), "ตัดตามคลิปต้นแบบ" to number(t.clipWithReference))
    return cut + listOf("ให้ AI วางเทมเพลต" to number(t.template), "รูปประกอบที่ AI วาด หนึ่งรูป" to number(t.image), "ขอแก้คลิป หนึ่งครั้ง" to number(t.revise))
}

@Composable
private fun Entries(rows: List<CreditEntry>, total: Int, all: Boolean, onAll: () -> Unit) {
    if (rows.isEmpty()) return Text("ยังไม่มีรายการ ให้ AI ตัดคลิปแรกแล้วจะเห็นว่าใช้ไปกี่เครดิต", style = Type.Sm, color = Palette.Ink2)
    Column {
        (if (all) rows else rows.take(FirstEntries)).forEachIndexed { i, r ->
            if (i > 0) Hairline()
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.title)
                    Text(thDate(r.at), style = Type.Sm, color = Palette.Ink2)
                }
                NumberText(r.amount, style = Type.Base.medium, color = if (r.credits > 0) Palette.Good else if (r.free) Palette.Ink2 else Palette.Ink)
            }
        }
        if (!all && total > FirstEntries) PillButton("ดูทั้งหมด $total รายการ", onAll, Modifier.padding(top = 6.dp), kind = ButtonKind.Line)
    }
}

private val CreditWork = mapOf(
    "clip" to "ให้ AI ตัดคลิป", "template" to "ให้ AI วางเทมเพลต", "revise" to "ขอแก้คลิป", "image" to "รูปประกอบ", "style" to "อ่านสไตล์จากคลิปตัวอย่าง", "match" to "ให้ AI หาครีเอเตอร์",
    "script" to "เขียนบทและช่วงเปิดคลิป", "hooks" to "ทำช่วงเปิด 3 แบบ", "lemon8" to "แปลงเป็นโพสต์ Lemon8", "writing" to "ช่วยร่างข้อความ", "grant" to "ได้รับเครดิต",
)
private val CreditEntry.title get() = (if (what == "grant") note?.ifEmpty { null } else null) ?: CreditWork[what] ?: "งาน AI"
private val CreditEntry.amount
    get() = when {
        free -> "ฟรี (ปกติ ${abs(credits).whole})"
        credits > 0 -> "+${number(credits)}"
        credits == 0.0 -> "น้อยกว่า 1"
        else -> "-${number(-credits)}"
    }
