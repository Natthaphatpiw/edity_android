package com.edity.app.market.pay

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.format.number
import com.edity.app.core.generated.PaymentCatalog
import com.edity.app.core.generated.PaymentOrder
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.core.upload.text
import com.edity.app.design.BackHandler
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.ErrorState
import com.edity.app.design.FormPage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Skeleton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute

/** Paying for one thing with PromptPay, whatever it is: an order, a plan, a pack, a boost. Credits without a target start with the choice of how many */
@Composable
fun CheckoutScreen(route: MarketRoute.Checkout) {
    val catalog = resource("pay catalog") { Api.get<PaymentCatalog>("/v1/payments/catalog") }
    var kind by rememberSaveable { mutableStateOf(route.kind) }
    var target by rememberSaveable { mutableStateOf(route.target ?: if (route.kind == "credits") null else "") }
    val chosen = route.kind == "credits" && route.target == null
    val features = AppConfig.now.features
    val item = target
    val c = catalog.data
    when {
        isDigital(kind) && !features.digitalSales && chosen -> AboutCredits()
        !features.payments || (isDigital(kind) && !features.digitalSales) -> Closed(payTitle(kind), "ตอนนี้ยังซื้อรายการนี้ในแอปไม่ได้ งานที่ทำค้างไว้ยังอยู่ครบ")
        c == null -> Page(payTitle(kind)) { loaded(catalog, skeleton = { Skeleton(Modifier.fillMaxWidth().height(380.dp), Corner.card) }) {} }
        c.mode == "closed" -> Closed(payTitle(kind), "ตอนนี้ Edity ยังไม่เปิดรับชำระเงิน เปิดเมื่อไรปุ่มนี้จะใช้ได้ทันที งานที่ทำค้างไว้ยังอยู่ครบ")
        item == null -> TopUpChoice(c) { k, id -> kind = k; target = id }
        else -> {
            val desk = retain("pay", Session.user?.id, kind, item) { PayDesk(kind, item, it) }
            PaySteps(desk, c, onOther = if (chosen) ({ target = null; kind = "credits" }) else null)
        }
    }
}

internal fun payTitle(kind: String) = when (kind) {
    "credits" -> "เติมเครดิต"
    "order" -> "ชำระเงินเข้า Safe Pay"
    "job_featured" -> "ดันประกาศขึ้นบนสุด"
    else -> "ชำระเงิน"
}

@Composable
private fun Closed(title: String, text: String) {
    val nav = LocalNav.current
    FormPage(title, bottom = { PillButton("ปิด", { nav.back() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large) }) { EdityCard { Text(text) } }
}

@Composable
private fun PaySteps(desk: PayDesk, catalog: PaymentCatalog, onOther: (() -> Unit)?) {
    val nav = LocalNav.current
    val p = desk.payment
    BackHandler(onOther != null && p?.status != "paid" && p?.status != "review" && !desk.sending.busy) { onOther?.invoke() }
    when {
        p == null -> FormPage(payTitle(desk.kind)) {
            val e = desk.opening.error
            if (e == null) EdityCard { Skeleton(Modifier.size(140.dp, 44.dp)); Skeleton(Modifier.padding(vertical = 18.dp).align(Alignment.CenterHorizontally).size(220.dp)); SkeletonRows(2) }
            else EdityCard { ErrorState(e.message, desk::open) }
        }
        p.status == "paid" -> Paid(p) { nav.back() }
        p.status == "review" -> {
            LaunchedEffect(desk) { desk.watch() }
            FormPage("ได้รับสลิปแล้ว รอทีมงานตรวจ", bottom = { PillButton("ปิด", { nav.back() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large) }) {
                SkyCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Duo(DuoIcon.Clock, size = 28.dp)
                        Column(Modifier.weight(1f)) {
                            Text(p.label)
                            NumberText(baht(p.amountThb), style = Type.Xl2)
                            Text("ปิดหน้านี้ได้เลย ตรวจแล้วระบบเพิ่มให้เอง", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.N700)
                        }
                    }
                }
            }
        }
        p.mode == "test" -> FormPage(
            payTitle(desk.kind),
            bottom = {
                desk.sending.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
                PillButton("ทดลองว่าจ่ายแล้ว", desk::pretend, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = desk.sending.busy)
                if (onOther != null) PillButton("เลือกแพ็กอื่น", onOther, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large, enabled = !desk.sending.busy)
            },
        ) {
            EdityCard {
                Text(p.label, color = Palette.Ink2)
                NumberText(baht(p.amountThb), Modifier.padding(bottom = 12.dp), style = Type.Xl3)
                Notice("โหมดทดสอบ ไม่มีการเก็บเงินจริง", tone = NoticeTone.Warn)
            }
        }
        else -> PromptPay(desk, p, catalog.taxInvoice, onOther)
    }
}

@Composable
private fun Paid(p: PaymentOrder, onDone: () -> Unit) {
    FormPage("รับเงินแล้ว", onBack = null, bottom = { PillButton("ทำงานต่อ", onDone, Modifier.fillMaxWidth(), size = ButtonSize.Large) }) {
        BackHandler(onBack = onDone)
        SkyCard {
            Row(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Duo(DuoIcon.Receipt, size = 28.dp)
                Column(Modifier.weight(1f)) {
                    Text(p.label, style = Type.Base.medium)
                    NumberText(baht(p.amountThb), style = Type.Xl3)
                    if (p.creditsGrant > 0) Text("ได้ ${number(p.creditsGrant)} เครดิต" + Session.user?.let { " ตอนนี้มี ${number(it.credits.coerceAtLeast(0.0))} เครดิต" }.orEmpty(), style = Type.Sm, color = Palette.N700)
                }
            }
        }
    }
}
