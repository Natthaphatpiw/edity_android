package com.edity.app.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.Hosts
import com.edity.app.core.format.baht
import com.edity.app.core.format.number
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.CreatorTaxInfo
import com.edity.app.core.generated.FinanceSummary
import com.edity.app.core.generated.PayStatuss
import com.edity.app.core.generated.Payout
import com.edity.app.core.generated.PlannerItem
import com.edity.app.core.media.openLink
import com.edity.app.core.net.Api
import com.edity.app.core.state.Ask
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.firstOf
import com.edity.app.core.state.page
import com.edity.app.core.state.pagesAfter
import com.edity.app.core.state.resource
import com.edity.app.core.state.toTheEnd
import com.edity.app.core.upload.address
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Glyph
import com.edity.app.design.Hairline
import com.edity.app.design.MoreRows
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.RoundIconButton
import com.edity.app.design.Skeleton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.hub.money.Books
import com.edity.app.hub.money.ClientsCard
import com.edity.app.hub.money.LateMoney
import com.edity.app.hub.money.MonthsCard
import com.edity.app.hub.money.account
import com.edity.app.hub.money.canBePaid
import com.edity.app.hub.money.hasTaxDoc
import com.edity.app.hub.money.moneyDay
import com.edity.app.hub.money.toAccount
import com.edity.app.hub.money.withheld
import com.edity.app.hub.money.year
import com.edity.app.hub.money.yearFile
import com.edity.app.hub.planner.open
import com.edity.app.market.pct
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.Facts
import com.edity.app.shared.PickPill
import com.edity.app.shared.share
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A creator's year in money. Totals, jobs and late payments are for everyone; papers, the 50 ทวิ folder, the numbers
 * per month and the spreadsheet are part of Pro (the API holds the same line).
 */
@Composable
fun FinanceScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    var year by rememberSaveable { mutableIntStateOf(Books.thisYear) }
    val money = Changes["planner"] + Changes["tax info"]
    val book = resource("books", year, on = "planner") { Api.get<FinanceSummary>("/v1/hub/finance/summary", "year" to year) }
    var seen by rememberSaveable { mutableIntStateOf(money) }
    LaunchedEffect(money) { if (money != seen) { seen = money; book.reload() } }
    val f = book.data
    val edity = f?.fromEdityThb ?: 0.0
    val nothing = f == null || f.isPro && f.paidCount == 0.0 && edity == 0.0
    val export = action("year file")

    Page(
        "การเงินและภาษี", onRefresh = { book.refresh() },
        actions = {
            RoundIconButton("ไฟล์ Excel ของปี ${Books.be(year)}", {
                if (f?.isPro == true) export.run {
                    val payouts = firstOf(f.payouts, f.payoutsPage).toTheEnd(Payout::id) { payoutsPage(it, year) }.items
                    context.share(withContext(Dispatchers.IO) { yearFile(f, payouts) }, "text/csv", "รายได้ปี ${Books.be(year)}")
                } else nav.open(HubRoute.HubPlan)
            }, glyph = Glyph.Share, enabled = !nothing && !export.busy)
        },
    ) {
        loaded(book, { Column(verticalArrangement = Arrangement.spacedBy(Space.cards)) { Skeleton(Modifier.fillMaxWidth().height(290.dp), Corner.card); EdityCard { SkeletonRows(4) } } }) { f ->
            item("total") { YearTotal(f, year, edity) { year = it } }
            val late = f.overdue30 + f.overdue15
            if (late.isNotEmpty()) item("late") { LateMoney(late, f.taxInfo) }
            item("jobs") {
                EdityCard {
                    CardHead("งานปี ${Books.be(year)}")
                    if (f.items.isEmpty()) EmptyState("ยังไม่มีงานที่มีค่าจ้างในปี ${Books.be(year)}", text = "เพิ่มงานหรือรายรับในแพลนเนอร์แล้วใส่ยอดเงิน งานนั้นจะขึ้นที่นี่พร้อมออกเอกสารได้", icon = DuoIcon.Coin, action = "เปิดแพลนเนอร์", onAction = { nav.open(HubRoute.Planner()) })
                    f.items.forEachIndexed { i, it -> key(it.id) { if (i > 0) Hairline(); MoneyRow(it, f.isPro) } }
                }
            }
            if (f.payouts.isNotEmpty()) item("payouts") { PayoutsCard(f, year) }
            if (f.isPro) {
                if (f.byMonth.isNotEmpty()) item("months") { MonthsCard(f.byMonth) }
                if (f.byBrand.isNotEmpty()) item("clients") { ClientsCard(f.byBrand) }
            } else item("pro") {
                EdityCard {
                    CardHead("สรุปทั้งปีและเอกสารอยู่ในแพ็กเกจ Pro", sub = "รายได้รายเดือน ลูกค้ารายไหนจ่ายเร็ว ออกใบเสนอราคา ใบแจ้งหนี้ ใบเสร็จ เก็บใบ 50 ทวิ และไฟล์ Excel ไว้ใช้ตอนยื่นภาษี")
                    PillButton("ดูแพ็กเกจ Pro", { nav.open(HubRoute.HubPlan) }, Modifier.padding(top = 14.dp), kind = ButtonKind.Line)
                }
            }
            item("issuer") { IssuerCard(f.taxInfo) }
            item("foot") { Text("ตัวเลขทั้งหมดมาจากรายการที่คุณบันทึก นับตามวันที่ได้รับเงิน ใช้ประกอบการยื่นภาษีได้ แต่ควรตรวจกับนักบัญชีหรือกรมสรรพากรก่อนยื่นจริง", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.Ink2) }
        }
    }
}

/** the year in one look: what reached the account, then how it got there and what is still out */
@Composable
private fun YearTotal(f: FinanceSummary, year: Int, edity: Double, onYear: (Int) -> Unit) {
    val noDoc = f.items.count { it.pay == PayStatuss.PAID && (it.whtPct ?: 0.0) > 0 && !it.hasTaxDoc }
    val years = (listOf(year, Books.thisYear) + f.years.map { it.toInt() }).distinct().sortedDescending()
    SkyCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("รับสุทธิ", Modifier.weight(1f), style = Type.Row.medium, color = Palette.N700)
            PickPill("ปีภาษี", years.map { it to "ปี ${Books.be(it)}" }, year, onYear)
        }
        NumberText(baht(f.netThb), style = Type.Xl3)
        Column(Modifier.padding(top = 8.dp)) {
            YearFigure("รอโอน", f.pendingThb, if (f.pendingCount > 0) "${f.pendingCount.toInt()} งาน" else "ไม่มีค้าง")
            Hairline()
            YearFigure("รายได้ก่อนหักภาษี", f.grossThb, if (f.paidCount > 0) "ได้รับแล้ว ${f.paidCount.toInt()} งาน" else "ยังไม่มีงานที่ได้รับเงิน")
            Hairline()
            YearFigure("ถูกหัก ณ ที่จ่าย", f.whtThb, if (noDoc > 0) "ยังขาดใบ 50 ทวิ $noDoc งาน" else if (f.whtThb > 0) "มีใบ 50 ทวิ ครบ" else "ไม่มีรายการที่ถูกหัก")
        }
        if (edity > 0) Text("ยังไม่รวมเงินจาก Edity ${baht(edity)} ที่โอนในปีนี้ ดูรายการด้านล่าง ไฟล์ Excel รวมให้แล้ว", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.N700)
    }
}

@Composable
private fun YearFigure(name: String, n: Double, note: String) = Row(Modifier.padding(vertical = 10.dp).semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
    Column(Modifier.weight(1f)) { Text(name, style = Type.Row); Text(note, style = Type.Sm, color = Palette.N700) }
    NumberText(baht(n), style = Type.Lg.semibold)
}

/** one job: what reached or will reach the account, and the two things to do with it */
@Composable
private fun MoneyRow(i: PlannerItem, isPro: Boolean) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val taken = (i.whtPct ?: 0.0) > 0
    Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(i.title, style = Type.Base.medium)
                Facts(
                    i.brand, when (i.pay) { PayStatuss.PAID -> "ได้รับเงิน ${thDate(i.moneyDay)}"; PayStatuss.WAITING -> "รอโอน"; else -> "ยังไม่ตกลงกัน ไม่นับในยอดรวม" },
                    if (taken) "หัก ${pct(i.whtPct ?: 0.0)}" else null, if (taken && !i.hasTaxDoc) "ยังไม่มีใบ 50 ทวิ" else null,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                NumberText(baht(i.amount - i.withheld), style = Type.Lg.semibold)
                if (i.withheld > 0) Text("จาก ${baht(i.amount)}", style = Type.Sm.tabular, color = Palette.Ink2)
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PillButton("ออกเอกสาร", { nav.open(if (isPro) HubRoute.JobPapers(i.id) else HubRoute.HubPlan) }, kind = ButtonKind.Line)
            PillButton("เงินและภาษี", { nav.open(HubRoute.JobMoney(i.id)) }, kind = ButtonKind.Line)
            if (i.hasTaxDoc) PillButton("เปิดใบ 50 ทวิ", { context.openLink(Hosts.absolute(i.taxDocUrl.orEmpty())) }, kind = ButtonKind.Line)
        }
    }
}

private suspend fun payoutsPage(ask: Ask, year: Int) = page<Payout>(ask, "/v1/hub/finance/payouts", "year" to year)

/** what Edity itself owes or has paid: work hired on Edity, style packs, template royalties */
@Composable
private fun PayoutsCard(f: FinanceSummary, year: Int) {
    val nav = LocalNav.current
    val list = pagesAfter("payouts", year, first = remember(f) { firstOf(f.payouts, f.payoutsPage) }, key = Payout::id) { payoutsPage(it, year) }
    val payouts = list.items
    EdityCard {
        CardHead("เงินจาก Edity ${number(list.total.toDouble())}", sub = "งานที่จ้างผ่าน Edity และยอดขายของคุณบน Edity โอนในปี ${Books.be(year)} รวมรายการที่ยังรอโอน ไม่รวมในยอดด้านบน")
        if (!f.taxInfo.canBePaid && payouts.any { it.status == "pending" }) Notice("ใส่พร้อมเพย์หรือเลขบัญชีก่อน Edity จึงโอนให้ได้", Modifier.padding(top = 12.dp), NoticeTone.Warn, "ไปใส่เลย") { nav.open(HubRoute.TaxInfo) }
        payouts.forEachIndexed { i, p ->
            if (i > 0) Hairline()
            Row(Modifier.padding(vertical = 12.dp).semantics(mergeDescendants = true) { }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(p.label, style = Type.Base.medium)
                    Facts("ยอดเต็ม ${baht(p.grossThb)}", "ค่าบริการ ${baht(p.feeThb)}", if (p.whtThb > 0) "ภาษีหัก ณ ที่จ่าย ${baht(p.whtThb)}" else null)
                    Tag((when (p.status) { "paid" -> "โอนแล้ว"; "void" -> "ยกเลิก"; else -> "รอ Edity โอน" }) + if (p.paidAt.isNullOrEmpty()) "" else " ${thDate(p.paidAt)}", tone = if (p.status == "paid") TagTone.Good else TagTone.Plain)
                }
                NumberText(baht(p.toAccount), style = Type.Lg.semibold)
            }
        }
        MoreRows(list)
    }
}

/** who issues the papers and where clients and Edity send the money, as it stands */
@Composable
private fun IssuerCard(tax: CreatorTaxInfo) {
    val nav = LocalNav.current
    val lines = listOf("ชื่อ" to tax.fullName, "เลขผู้เสียภาษี" to tax.taxId, "ที่อยู่" to tax.address, "พร้อมเพย์" to tax.promptPayId, "บัญชี" to tax.account).filter { it.second.isNotEmpty() }
    EdityCard {
        CardHead("ข้อมูลผู้ออกเอกสารและรับเงิน", sub = "ขึ้นบนเอกสารทุกใบ และเป็นบัญชีที่ Edity ใช้โอนเงินให้คุณ ไม่แสดงในโปรไฟล์")
        lines.forEach { (name, value) -> PairRow(name, value) }
        PillButton(if (lines.isEmpty()) "ใส่ข้อมูล" else "แก้ไข", { nav.open(HubRoute.TaxInfo) }, Modifier.padding(top = 12.dp), kind = ButtonKind.Line)
    }
}
