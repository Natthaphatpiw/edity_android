package com.edity.app.employer.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.EmployerKinds
import com.edity.app.core.generated.EmployerProfile
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.Heading
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.employer.MyEmployer
import com.edity.app.employer.ProductCategories
import com.edity.app.employer.ShopName
import com.edity.app.hub.planner.open
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.shared.CallError
import com.edity.app.shared.ChipPick
import com.edity.app.shared.ChipPicks
import com.edity.app.shared.askBeforeLeaving

/** first visit: the three things Edity needs to know about who is hiring */
@Composable
internal fun EmployerStart(onDone: (EmployerProfile) -> Unit) {
    val nav = LocalNav.current
    var name by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(EmployerKinds.SHOP) }
    var categories by rememberSaveable { mutableStateOf(listOf<String>()) }
    var asked by rememberSaveable { mutableStateOf(false) }
    val save = action("start hiring")
    val leave = askBeforeLeaving(name.isNotBlank() && !save.busy)
    FormPage(
        "สำหรับนายจ้าง", onBack = leave,
        bottom = {
            CallError(save.error)
            PillButton(if (save.busy) "กำลังบันทึก" else "เริ่มใช้งาน", {
                asked = true
                if (ShopName(name) == null) save.run {
                    val made = Api.put<MyEmployer>("/v1/employer/profile", json("name" to name.trim(), "kind" to kind, "categories" to categories)).employer ?: return@run
                    onDone(made)
                    Changes.tell("employer")
                }
            }, Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = save.busy)
        },
    ) {
        Column(Modifier.padding(horizontal = Space.text), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Heading("เริ่มจากบอกว่าใครเป็นคนจ้าง", style = Type.Xl2)
            Text("ครีเอเตอร์จะเห็นชื่อนี้บนประกาศงานของคุณ ใช้เวลาไม่ถึงนาที ข้อมูลที่เหลือกลับมาเติมทีหลังได้ในหน้าข้อมูลนายจ้าง", color = Palette.N700)
        }
        EdityCard {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                EdityTextField(name, { name = it }, label = "ชื่อร้านหรือแบรนด์", placeholder = "เช่น สบู่บ้านสวน", check = ShopName, asked = asked, maxLength = 60, ime = ImeAction.Done)
                Labelled("ประเภท") { ChipPick(Labels.employerKinds, kind, { kind = it }) }
                Labelled("หมวดสินค้า (ไม่บังคับ)", help = "เลือกได้ไม่เกิน 4") { ChipPicks(ProductCategories, categories, { categories = it }, most = 4) }
            }
        }
        Column(Modifier.padding(horizontal = Space.text)) {
            Text("ยังไม่กรอกก็ค้นหาและเก็บรายชื่อครีเอเตอร์ได้ ชื่อนี้จำเป็นตอนลงประกาศงานเท่านั้น", style = Type.Sm, color = Palette.Ink2)
            LinkButton("ข้ามไปหาครีเอเตอร์ก่อน", { nav.open(EmployerRoute.Find) }, Modifier.offset(x = (-8).dp))
        }
    }
}
