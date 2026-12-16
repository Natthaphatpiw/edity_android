package com.edity.app.account

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.Order
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.Paged
import com.edity.app.core.net.json
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.Hairline
import com.edity.app.design.ListRow
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PillButton
import com.edity.app.design.Toasts
import com.edity.app.market.Points
import com.edity.app.market.order.post
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute

private const val Word = "ลบบัญชี"

/** Deleting the account for good: what goes, what stays, what has to be finished first, then a word typed by hand */
@Composable
fun DeleteAccountScreen() {
    val nav = LocalNav.current
    // the server decides; this only shows beforehand what is still open
    val open = resource("open orders", on = "orders") { Api.get<Paged<Order>>("/v1/market/orders").items.filter { it.status !in listOf("completed", "cancelled", "refunded") } }
    val remove = action("remove")
    var word by rememberSaveable { mutableStateOf("") }
    fun go() = remove.run {
        try {
            Api.post<Unit>("/v1/me/delete", json("confirm" to "DELETE"))
        } catch (e: ApiException) {
            if (e.code == "orders") open.reload()
            throw e
        }
        Toasts.show("ลบบัญชีแล้ว ออกจากระบบทุกอุปกรณ์แล้ว ถ้าอยากกลับมา ใช้อีเมลเดิมสมัครใหม่ได้")
        nav.signOut()
    }
    FormPage("ลบบัญชี", bottom = { PillButton("ลบบัญชีถาวร", ::go, Modifier.fillMaxWidth(), kind = ButtonKind.Delete, size = ButtonSize.Large, enabled = word.trim() == Word, busy = remove.busy) }) {
        EdityCard {
            CardHead("ลบบัญชีถาวร", sub = "ลบโปรไฟล์ คลิปในคลัง และทุกอย่างที่ Edity จำไว้ กู้คืนไม่ได้")
            Points(
                listOf(
                    "โปรไฟล์ พอร์ต บริการ ประกาศงาน คลิปในคลัง แพลนเนอร์ เทมเพลต และสไตล์ของคุณถูกลบ",
                    "เครดิตและแพ็กเกจที่เหลืออยู่ใช้ต่อไม่ได้",
                    "งานที่จบแล้ว คลิปที่ส่งให้ผู้จ้าง และหลักฐานการเงินยังเก็บไว้ โดยไม่มีชื่อคุณ",
                    "ใช้อีเมลเดิมสมัครใหม่ได้ แต่ไม่ได้เครดิตต้อนรับอีก",
                ),
                Modifier.padding(top = 14.dp),
            )
        }
        EdityCard {
            CardHead("ก่อนลบบัญชี", sub = "งานต้องจบหรือยกเลิกให้หมด และไม่มีเงินที่รอโอนหรือสลิปที่กำลังตรวจ")
            // a rehearsal with a sample creator is in the list too, but does not stand in the way
            open.data.orEmpty().forEachIndexed { i, o ->
                if (i > 0) Hairline()
                ListRow(o.title, sub = Labels.orderStatus[o.status], onClick = { nav.open(MarketRoute.OrderRoom(o.id)) })
            }
        }
        EdityCard {
            EdityTextField(word, { word = it; remove.error = null }, label = "พิมพ์ “$Word” เพื่อยืนยัน", ime = ImeAction.Done)
            remove.error?.let { Notice(it.message, Modifier.padding(top = 12.dp), tone = NoticeTone.Bad) }
        }
    }
}
