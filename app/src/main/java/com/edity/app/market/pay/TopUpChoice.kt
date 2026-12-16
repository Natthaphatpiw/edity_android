package com.edity.app.market.pay

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.number
import com.edity.app.core.generated.PaymentCatalog
import com.edity.app.core.session.Session
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.EdityCard
import com.edity.app.design.FormPage
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.semibold
import com.edity.app.market.Points
import com.edity.app.nav.LocalNav

private fun creditsLeft() = Session.user?.let { if (it.status == "trial") "ตอนนี้ใช้ AI ได้ฟรี" else "ตอนนี้เหลือ ${number(it.credits)} เครดิต" }

/** Choosing how many credits, or Pro */
@Composable
internal fun TopUpChoice(c: PaymentCatalog, onPick: (kind: String, id: String) -> Unit) {
    var picked by rememberSaveable { mutableStateOf(c.creditPacks.firstOrNull()?.id ?: Pro) }
    val price = if (picked == Pro) c.proPlan.priceThb else c.creditPacks.firstOrNull { it.id == picked }?.priceThb ?: 0.0
    FormPage(
        "เติมเครดิต", sub = creditsLeft(),
        bottom = { PillButton("ไปชำระเงิน ${baht(price)}", { if (picked == Pro) onPick("pro_plan", "") else onPick("credits", picked) }, Modifier.fillMaxWidth(), size = ButtonSize.Large) },
    ) {
        c.creditPacks.forEach { p ->
            Pack("${number(p.credits)} เครดิต", baht(p.priceThb), if (p.bonus > 0) "รวมแถม ${number(p.bonus)}" else null, picked == p.id) { picked = p.id }
        }
        if (Session.user?.plan != "pro") Pack("Edity Pro 30 วัน", baht(c.proPlan.priceThb), "ได้ ${number(c.proPlan.monthlyCredits)} เครดิต คลังวิดีโอใหญ่ขึ้น และค่าบริการรับงานเหลือครึ่งเดียว", picked == Pro) { picked = Pro }
    }
}

private const val Pro = "pro"

/** one pack: how much, what it costs, what is free on top */
@Composable
private fun Pack(title: String, price: String, text: String?, on: Boolean, onClick: () -> Unit) {
    EdityCard(Modifier.semantics { selected = on }.then(if (on) Modifier.border(2.dp, Palette.Ink, Corner.card) else Modifier), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                NumberText(title, style = Type.Lg.semibold)
                if (text != null) Text(text, style = Type.Sm, color = Palette.Ink2)
            }
            NumberText(price, style = Type.Lg.semibold)
        }
    }
}

/** where credits cannot be bought here: what they are for, no price, no link */
@Composable
internal fun AboutCredits() {
    val nav = LocalNav.current
    FormPage("เครดิต AI", sub = creditsLeft(), bottom = { PillButton("ปิด", { nav.back() }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large) }) {
        EdityCard { Points(listOf("เครดิตใช้เฉพาะตอนให้ AI ทำงาน งานที่ไม่สำเร็จไม่คิดเครดิต", "ตัดต่อเองใน Editor และเทมเพลตฟรีไม่ใช้เครดิต")) }
    }
}
