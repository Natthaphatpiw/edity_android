package com.edity.app.employer

import android.net.Uri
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
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.EmployerKinds
import com.edity.app.core.generated.EmployerProfile
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.Api
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.upload.text
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonSize
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.Hairline
import com.edity.app.design.Labelled
import com.edity.app.design.LinkButton
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.semibold
import com.edity.app.employer.campaign.name
import com.edity.app.hub.planner.open
import com.edity.app.market.FormCard
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.CallError
import com.edity.app.shared.Check
import com.edity.app.shared.Checks
import com.edity.app.shared.ChipPick
import com.edity.app.shared.ChipPicks
import com.edity.app.shared.Facts
import com.edity.app.shared.PictureField
import com.edity.app.shared.askBeforeLeaving
import com.edity.app.shared.jsonSaver

/** Who is hiring. The shop's part shows on job posts; the contact person reaches a creator only inside an order */
@Composable
fun EmployerProfileScreen() {
    val mine = myEmployer()
    // the form starts once: a later reading must not replace what is being typed
    val d = mine.data
    if (d == null) Page("ข้อมูลนายจ้าง", onRefresh = { mine.refresh() }) { loaded(mine, { EdityCard { SkeletonRows(5) } }) { } }
    else ShopForm(d.employer) { mine.data = MyEmployer(it) }
}

@Composable
private fun ShopForm(now: EmployerProfile?, onSaved: (EmployerProfile) -> Unit) {
    val nav = LocalNav.current
    val blank = EmployerProfile(kind = EmployerKinds.SHOP)
    var saved by rememberSaveable(stateSaver = jsonSaver<EmployerProfile?>()) { mutableStateOf(now) }
    var f by rememberSaveable(stateSaver = jsonSaver<EmployerProfile>()) { mutableStateOf(now?.let { if (it.kind.isEmpty()) it.copy(kind = EmployerKinds.SHOP) else it } ?: blank) }
    var kept by rememberSaveable(stateSaver = jsonSaver<EmployerProfile>()) { mutableStateOf(f) }
    var asked by rememberSaveable { mutableStateOf(false) }
    var badShop by rememberSaveable { mutableStateOf(false) }
    var badSite by rememberSaveable { mutableStateOf(false) }
    val save = action("save shop")
    val leave = askBeforeLeaving(f != kept && !save.busy)

    suspend fun send() {
        val shop = f.shopUrl.trim()
        val site = f.website.trim()
        val out = Api.put<MyEmployer>(
            "/v1/employer/profile",
            json(
                "name" to f.name.trim(), "kind" to f.kind, "logo" to f.logo.orEmpty(), "about" to f.about, "categories" to f.categories, "city" to f.city, "shopUrl" to shop, "website" to site,
                "contactName" to f.contactName, "contactLine" to f.contactLine, "contactPhone" to f.contactPhone,
            ),
        ).employer ?: return
        // the server keeps a link only when it is a real address; say so instead of dropping it quietly
        badShop = shop.isNotEmpty() && out.shopUrl.isEmpty()
        badSite = site.isNotEmpty() && out.website.isEmpty()
        kept = out
        f = out.copy(shopUrl = if (badShop) f.shopUrl else out.shopUrl, website = if (badSite) f.website else out.website)
        saved = out
        onSaved(out)
        Changes.tell("employer")
        if (badShop || badSite) Toasts.show("บันทึกส่วนอื่นแล้ว แต่มีลิงก์ที่ใช้ไม่ได้ ดูที่ช่องลิงก์")
    }
    FormPage(
        "ข้อมูลนายจ้าง", onBack = leave,
        bottom = {
            CallError(save.error)
            PillButton(
                if (save.busy) "กำลังบันทึก" else if (saved == null) "บันทึกและเริ่มใช้งาน" else "บันทึกข้อมูล", { asked = true; if (ShopName(f.name) != null) Toasts.show("ยังบันทึกไม่ได้ ใส่ชื่อร้านหรือแบรนด์ก่อน") else save.run { send() } },
                Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = saved == null || f != kept, busy = save.busy, done = save.done && !badShop && !badSite,
            )
        },
    ) {
        Text("ครีเอเตอร์เห็นข้อมูลร้านบนประกาศงานของคุณ ยิ่งรู้ว่าใครจ้าง ก็ยิ่งกล้ายื่นข้อเสนอ", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700)
        SeenByCreators(f, saved)
        FormCard("ร้านหรือแบรนด์", sub = "ส่วนนี้ครีเอเตอร์เห็นบนประกาศงานของคุณ") {
            PictureField("โลโก้หรือรูปร้าน", f.logo.orEmpty(), { f = f.copy(logo = it.ifEmpty { null }) }, "logo", round = true)
            EdityTextField(f.name, { f = f.copy(name = it) }, label = "ชื่อร้านหรือแบรนด์", check = ShopName, asked = asked, maxLength = 60, ime = ImeAction.Next)
            Labelled("ประเภท") { ChipPick(Labels.employerKinds, f.kind, { f = f.copy(kind = it) }) }
            TextArea(f.about, { f = f.copy(about = it) }, label = "เกี่ยวกับร้าน (ไม่บังคับ)", help = "ขายอะไร ขายมานานแค่ไหน ลูกค้าเป็นใคร เขียนสั้น ๆ พอ", minLines = 3, maxLines = 9, maxLength = 600)
            Labelled("หมวดสินค้า (ไม่บังคับ)", help = "เลือกได้ไม่เกิน 4") { ChipPicks(ProductCategories, f.categories, { f = f.copy(categories = it) }, most = 4) }
            EdityTextField(f.city, { f = f.copy(city = it) }, label = "จังหวัด (ไม่บังคับ)", placeholder = "เช่น เชียงใหม่", maxLength = 60, ime = ImeAction.Next)
        }
        FormCard("ช่องทางขาย", sub = "ให้ครีเอเตอร์เปิดดูสินค้าจริงก่อนตัดสินใจรับงาน") {
            EdityTextField(f.shopUrl, { f = f.copy(shopUrl = it); badShop = false }, label = "ลิงก์ร้าน (ไม่บังคับ)", placeholder = "shopee.co.th/ชื่อร้าน", help = "ร้านใน TikTok Shop, Shopee, Lazada หรือ LINE OA", error = if (badShop) "ลิงก์นี้ใช้ไม่ได้ จึงยังไม่ได้บันทึก ตรวจว่าพิมพ์ครบ เช่น shopee.co.th/ชื่อร้าน" else null, check = Checks.site, keyboard = KeyboardType.Uri, maxLength = 200, ime = ImeAction.Next)
            EdityTextField(f.website, { f = f.copy(website = it); badSite = false }, label = "เว็บไซต์ (ไม่บังคับ)", placeholder = "www.ชื่อร้าน.com", error = if (badSite) "ลิงก์นี้ใช้ไม่ได้ จึงยังไม่ได้บันทึก ตรวจว่าพิมพ์ครบ เช่น www.ชื่อร้าน.com" else null, check = Checks.site, keyboard = KeyboardType.Uri, maxLength = 200, ime = ImeAction.Next)
        }
        FormCard("ผู้ติดต่อ", sub = "ไม่แสดงต่อสาธารณะ ครีเอเตอร์จะได้ข้อมูลนี้เฉพาะในออเดอร์ที่ตกลงจ้างกันแล้วเท่านั้น") {
            EdityTextField(f.contactName, { f = f.copy(contactName = it) }, label = "ชื่อผู้ติดต่อ (ไม่บังคับ)", maxLength = 60, autofill = ContentType.PersonFullName, ime = ImeAction.Next)
            EdityTextField(f.contactLine, { f = f.copy(contactLine = it) }, label = "LINE ID (ไม่บังคับ)", maxLength = 60, ime = ImeAction.Next)
            EdityTextField(f.contactPhone, { v -> f = f.copy(contactPhone = v.filter { it in '0'..'9' || it in "+- " }) }, label = "เบอร์โทร (ไม่บังคับ)", check = Checks.phone, keyboard = KeyboardType.Phone, maxLength = 20, autofill = ContentType.PhoneNumber)
        }
        if (saved != null && f == kept) LinkButton("ลงประกาศงาน", { nav.open(MarketRoute.JobNew()) })
    }
}

/** the one thing Edity must know about who is hiring */
internal val ShopName: Check = { if (it.trim().length < 2) "ใส่ชื่อร้านหรือแบรนด์ อย่างน้อย 2 ตัวอักษร" else null }

/** what a creator reads beside a job post, as it is typed */
@Composable
private fun SeenByCreators(f: EmployerProfile, saved: EmployerProfile?) {
    val name = f.name.trim()
    EdityCard {
        Text("ครีเอเตอร์จะเห็นบนประกาศงาน", style = Type.Sm, color = Palette.Ink2)
        Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(name.ifEmpty { "?" }, f.logo, size = 56.dp)
            Column(Modifier.weight(1f)) {
                Text(name.ifEmpty { "ยังไม่ได้ใส่ชื่อ" }, style = Type.Lg.semibold, color = if (name.isEmpty()) Palette.Ink2 else Palette.Ink)
                Facts(Labels.employerKinds[f.kind], f.city.trim())
            }
        }
        if (f.about.isNotBlank()) Text(f.about.trim(), Modifier.padding(top = 10.dp), style = Type.Sm, maxLines = 4)
        if (saved != null) {
            Hairline(Modifier.padding(vertical = 12.dp))
            Facts("ลงประกาศแล้ว ${saved.jobsPosted.toInt()} งาน", if (saved.hires > 0) "จ้างผ่าน Edity แล้ว ${saved.hires.toInt()} งาน" else "ยังไม่เคยจ้างผ่าน Edity")
        }
    }
}
