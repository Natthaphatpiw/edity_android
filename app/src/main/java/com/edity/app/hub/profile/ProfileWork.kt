package com.edity.app.hub.profile

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.number
import com.edity.app.core.generated.AgeGroups
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.PlatformStat
import com.edity.app.core.state.action
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.EdityTextField
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.Labelled
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.PlatformIcon
import com.edity.app.design.SkyCard
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Tick
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.market.FormCard
import com.edity.app.shared.Checks
import com.edity.app.shared.ChipPick
import com.edity.app.shared.ChipPicks
import com.edity.app.shared.NumberField
import com.edity.app.shared.OfferBox
import com.edity.app.shared.PriceCoach
import com.edity.app.shared.jsonSaver
import com.edity.app.shared.maxFollowers
import com.edity.app.shared.maxViews

/** what employers need before the profile may open, each point ticked as it is filled in */
@Composable
internal fun ProfileChecklist(missing: List<String>, published: Boolean) {
    if (published) {
        if (missing.isNotEmpty()) Notice("ถ้าบันทึกตอนนี้ โปรไฟล์จะกลับเป็นฉบับร่างจนกว่าจะกรอกครบ ยังขาด ${missing.joinToString(" และ ") { Labels.profileField[it].orEmpty() }}", tone = NoticeTone.Warn)
        return
    }
    SkyCard {
        CardHead("ต้องมีก่อนเปิดโปรไฟล์", sub = "กรอกเท่าที่มีก่อนได้ บันทึกเป็นฉบับร่างแล้วกลับมาต่อทีหลังได้")
        Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Labels.profileField.forEach { (id, name) ->
                val done = id !in missing
                Row(Modifier.clearAndSetSemantics { contentDescription = name; stateDescription = if (done) "ครบแล้ว" else "ยังไม่ครบ" }, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Tick(done = done)
                    Text(name, style = if (done) Type.Base else Type.Base.medium, color = if (done) Palette.N700 else Palette.Ink)
                }
            }
        }
        Text("ที่เหลือไม่บังคับ แต่โปรไฟล์ที่บอกสไตล์คลิป คนดู และราคา จะถูกจับคู่กับงานได้ตรงกว่า", style = Type.Sm, color = Palette.N700)
    }
}

/** the channels with their numbers: pick one, its fields open under it */
@Composable
internal fun ProfileChannels(platforms: List<PlatformStat>, onChange: (List<PlatformStat>) -> Unit) {
    FormCard("ช่องทางและยอดผู้ติดตาม", sub = "เลือกช่องที่ลงงานจริง แล้วใส่ตัวเลขตามที่เห็นในช่อง นายจ้างเปิดลิงก์ไปเช็กได้ ตัวเลขที่ไม่ตรงทำให้เสียงานมากกว่าได้งาน") {
        ChipPicks(Labels.platforms, platforms.map { it.platform }, { now -> onChange(now.map { p -> platforms.firstOrNull { it.platform == p } ?: PlatformStat(p) }) })
        platforms.forEach { p ->
            fun put(n: PlatformStat) = onChange(platforms.map { if (it.platform == p.platform) n else it })
            key(p.platform) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Hairline()
                    val name = Labels.platforms[p.platform].orEmpty()
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlatformIcon(p.platform, size = 22.dp, named = false)
                        Heading(name, style = Type.Lg.semibold)
                    }
                    NumberField("ผู้ติดตาม", p.followers, { put(p.copy(followers = it)) }, suffix = "คน")
                    NumberField("ยอดดูเฉลี่ยต่อคลิป", p.avgViews, { put(p.copy(avgViews = it)) }, suffix = "ครั้ง")
                    EdityTextField(p.url.orEmpty(), { put(p.copy(url = it)) }, label = "ลิงก์ช่อง", placeholder = "https://", keyboard = KeyboardType.Uri, maxLength = 200)
                }
            }
        }
    }
}

@Composable
internal fun ProfileAudience(f: ProfileDraft, onChange: (ProfileDraft) -> Unit) {
    FormCard("คนดูของคุณ", sub = "ไม่บังคับ แต่ช่วยให้นายจ้างและตัวช่วยหาครีเอเตอร์ของ Edity จับคู่งานได้ตรงขึ้น ดูได้จากหน้าสถิติของช่อง") {
        EdityTextField(
            f.femalePct, { t -> val n = t.filter(Char::isDigit).take(3); if ((n.toIntOrNull() ?: 0) <= 100) onChange(f.copy(femalePct = n)) },
            label = "สัดส่วนผู้หญิง", placeholder = "ไม่ระบุ", keyboard = KeyboardType.Number, suffix = "%",
        )
        Labelled("ช่วงอายุหลัก") { ChipPicks(AgeGroups.all.associateWith { it }, f.ages, { onChange(f.copy(ages = it)) }) }
        TextArea(f.audienceNote, { onChange(f.copy(audienceNote = it)) }, label = "เล่าเพิ่มเกี่ยวกับคนดู", placeholder = "เช่น ส่วนใหญ่เป็นคุณแม่มือใหม่ในต่างจังหวัด", minLines = 2, maxLines = 4, maxLength = 160)
    }
}

@Composable
internal fun ProfileWork(f: ProfileDraft, onChange: (ProfileDraft) -> Unit) {
    FormCard("การรับงาน") {
        Labelled("รูปแบบที่รับ", help = "เลือกได้หลายแบบ นายจ้างที่จ่ายเป็นค่าคอมหรือส่งของแลกรีวิวจะเห็นว่าคุณรับหรือไม่") { ChipPicks(Labels.dealTypes, f.dealTypes, { onChange(f.copy(dealTypes = it)) }) }
        NumberField("ราคาเริ่มต้นต่อคลิป", f.rateFrom, { onChange(f.copy(rateFrom = it)) }, suffix = "บาท", help = "เว้นว่างได้ ระบบจะใช้ราคาแพ็กเกจถูกสุดของบริการที่คุณลงแทน")
        RateHelp(f) { onChange(f.copy(rateFrom = it)) }
        Labelled("ตอนนี้รับงานไหม") { ChipPick(Labels.availability, f.availability, { onChange(f.copy(availability = it)) }) }
    }
}

/** a first price from Edity's formula, free */
@Composable
private fun RateHelp(f: ProfileDraft, take: (Double) -> Unit) {
    var coach by rememberSaveable(stateSaver = jsonSaver<PriceCoach?>()) { mutableStateOf(null) }
    var from by rememberSaveable { mutableStateOf("") }
    val ask = action("rate")
    OfferBox(
        "ไม่แน่ใจว่าควรตั้งเท่าไร ให้ Edity ประเมินจากผู้ติดตามและยอดดูที่กรอกไว้ ไม่ใช้เครดิต", if (coach == null) "ช่วยประเมินราคา" else "ประเมินใหม่",
        {
            ask.run {
                coach = PriceCoach.ask(f.niche, f.platforms, f.style)
                from = "คิดจากผู้ติดตาม ${number(f.platforms.maxFollowers)} คน ยอดดู ${number(f.platforms.maxViews)} ครั้ง"
            }
        },
        busy = "กำลังคิดราคา".takeIf { ask.busy }, error = ask.error,
    ) {
        coach?.rateCard?.let { r ->
            Hairline()
            PairRow("รีวิวลงในช่องของคุณ", baht(r.organic), strong = true)
            PairRow("ทำคลิปให้แบรนด์ลงเอง", baht(r.ugc), strong = true)
            PairRow("คลิปเดียว ช่วงเปิด 3 แบบ", baht(r.threeHooksBundle), strong = true)
            PairRow("เพิ่มสิทธิ์ยิงโฆษณา 30 วัน", "+" + baht(r.sparkAds30d), strong = true)
            PillButton(if (f.rateFrom == r.ugc) "ใช้ราคานี้อยู่" else "ใช้ ${baht(r.ugc)} เป็นราคาเริ่มต้น", { take(r.ugc) }, kind = ButtonKind.Line, size = ButtonSize.Small, enabled = f.rateFrom != r.ugc)
            Text("$from ${PriceCoach.Note}", style = Type.Sm, color = Palette.N700)
        }
    }
}

@Composable
internal fun ProfileContact(f: ProfileDraft, onChange: (ProfileDraft) -> Unit) {
    FormCard("ช่องทางติดต่อ", sub = "ไม่แสดงในโปรไฟล์ นายจ้างจะเห็นก็ต่อเมื่อสั่งงานและชำระเงินเข้า Safe Pay แล้วเท่านั้น") {
        EdityTextField(f.line, { onChange(f.copy(line = it)) }, label = "LINE ID", maxLength = 60, ime = ImeAction.Next)
        EdityTextField(f.phone, { t -> onChange(f.copy(phone = t.filter { it.isDigit() || it in "+- " })) }, label = "เบอร์โทร", check = Checks.phone, keyboard = KeyboardType.Phone, maxLength = 20, autofill = ContentType.PhoneNumber, ime = ImeAction.Next)
        EdityTextField(f.email, { onChange(f.copy(email = it)) }, label = "อีเมลรับงาน", check = Checks.email, keyboard = KeyboardType.Email, maxLength = 120, autofill = ContentType.EmailAddress)
    }
}
