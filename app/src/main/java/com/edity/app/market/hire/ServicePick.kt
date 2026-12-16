package com.edity.app.market.hire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.whole
import com.edity.app.core.generated.ServiceCard
import com.edity.app.core.generated.ServicePackage
import com.edity.app.core.net.json
import com.edity.app.design.CardHead
import com.edity.app.design.ChipFlow
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Labelled
import com.edity.app.design.NumberText
import com.edity.app.design.OptionCard
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.SkyCard
import com.edity.app.design.SwitchRow
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.market.AdRightsDays
import com.edity.app.market.FeeTable
import com.edity.app.market.Points
import com.edity.app.market.fees
import com.edity.app.market.pct
import kotlin.math.round
import kotlinx.serialization.Serializable

/** What the buyer has chosen of a service so far */
@Serializable
internal data class ServicePick(
    val tier: String? = null,
    val handoff: Boolean = false,
    /** null: whatever the package includes */
    val adDays: Int? = null,
    val note: String = "",
) {
    fun packageOf(s: ServiceCard) = s.packages.firstOrNull { it.tier == tier } ?: s.packages.firstOrNull()
    fun days(p: ServicePackage) = adDays ?: p.adDays
    private fun work(p: ServicePackage, f: FeeTable) = p.price + if (handoff) f.editableHandoffThb else 0.0
    fun fee(p: ServicePackage, f: FeeTable, pct: Double) = round(work(p, f) * pct / 100)
    fun total(p: ServicePackage, f: FeeTable, pct: Double) = work(p, f) + fee(p, f, pct)

    fun body(s: ServiceCard, p: ServicePackage) =
        json("serviceId" to s.id, "tier" to p.tier, "note" to note.trim().ifEmpty { null }, "editableHandoff" to handoff, "sparkAdsDays" to days(p))
}

private val AYear = Regex("""1\s*ปี|365""")
private val SomeDays = Regex("""(\d+)\s*วัน""")

/** the ad rights a package already talks about, as one of the lengths an order can hold */
internal val ServicePackage.adDays: Int
    get() {
        if (AYear.containsMatchIn(usageRights)) return 365
        val days = SomeDays.find(usageRights)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        return AdRightsDays.last { it.first <= days }.first
    }

@Composable
internal fun ServicePackages(s: ServiceCard, pick: ServicePick, own: Boolean, onPick: (ServicePick) -> Unit) {
    val p = pick.packageOf(s) ?: return
    EdityCard {
        CardHead("แพ็กเกจ")
        Column(Modifier.padding(top = 14.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            s.packages.forEach { x -> OptionCard(x.name, x.tier == p.tier, { onPick(pick.copy(tier = x.tier)) }, text = "ส่งงานใน ${x.days.whole} วัน แก้ได้ ${x.revisions.whole} ครั้ง", foot = baht(x.price)) }
        }
        if (p.description.isNotEmpty()) Text(p.description, Modifier.padding(top = 18.dp))
        Points(p.deliverables, Modifier.padding(top = 8.dp))
        if (p.usageRights.isNotEmpty()) Text("สิทธิ์นำคลิปไปยิงแอด: ${p.usageRights}", Modifier.padding(top = 8.dp), style = Type.Sm, color = Palette.Ink2)
        if (!own) {
            Hairline(Modifier.padding(vertical = 18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                val days = pick.days(p)
                Labelled("แบรนด์นำคลิปไปยิงแอดได้นานแค่ไหน", help = if (days > p.adDays) "นานกว่าที่แพ็กเกจนี้รวมไว้ คุยกับครีเอเตอร์ในแชตของออเดอร์ก่อนชำระเงิน" else null) {
                    ChipFlow(AdRightsDays, { it == days }, { onPick(pick.copy(adDays = it)) })
                }
                SwitchRow("รับไฟล์โปรเจกต์ด้วย +${baht(fees().editableHandoffThb)}", pick.handoff, { onPick(pick.copy(handoff = it)) }, sub = "เปิดใน Edity แล้วแก้ข้อความ ราคา หรือช่วงเปิดคลิปเองได้ โดยไม่ต้องถ่ายใหม่")
                TextArea(pick.note, { onPick(pick.copy(note = it)) }, label = "บอกครีเอเตอร์เพิ่ม (ไม่บังคับ)", placeholder = "สินค้า จุดขาย คำที่ห้ามพูด วันที่อยากให้โพสต์", maxLength = 1000)
            }
        }
    }
}

/** what it comes to, line by line */
@Composable
internal fun ServiceTotal(p: ServicePackage, pick: ServicePick, pct: Double, own: Boolean) {
    val f = fees()
    SkyCard {
        if (own) {
            NumberText(baht(p.price), style = Type.Xl2.semibold)
            Text("นี่คือบริการของคุณ", color = Palette.N700)
            return@SkyCard
        }
        Text(p.name, Modifier.padding(bottom = 4.dp), style = Type.Lg.medium)
        PairRow("ราคาแพ็กเกจ", baht(p.price))
        if (pick.handoff) PairRow("ไฟล์โปรเจกต์", baht(f.editableHandoffThb))
        PairRow("ค่าบริการ Safe Pay ${pct(pct)}", baht(pick.fee(p, f, pct)))
        PairRow("รวมที่ต้องชำระ", baht(pick.total(p, f, pct)), strong = true)
        Text("ยังไม่ตัดเงินตอนนี้ หน้าถัดไปมีข้อตกลงของงานให้อ่านก่อนชำระเข้า Safe Pay ครีเอเตอร์ได้รับเงินเมื่อคุณยืนยันงาน", Modifier.padding(top = 8.dp), style = Type.Sm, color = Palette.N700)
    }
}
