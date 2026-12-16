package com.edity.app.hub.plan

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.shared.NumberField
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToLong

/** Does the lower fee pay for the plan? Starts from the account's [real] orders of a month; empty for someone new */
@Composable
internal fun PlanSavings(real: Double, price: Double, gap: Double, credits: Double) {
    var typed by rememberSaveable { mutableStateOf<Double?>(null) }
    val volume = typed ?: real
    val saved = (volume * gap / 100).roundToLong().toDouble()
    EdityCard {
        CardHead("รับงานผ่าน Edity เดือนละ ${baht(ceil(price * 100 / gap))} ขึ้นไป ค่าบริการที่ลดลงคุ้มค่าแพ็กเกจ")
        NumberField("ค่าจ้างที่คุณรับผ่าน Edity ต่อเดือน", volume, { typed = it }, Modifier.padding(vertical = 14.dp), suffix = "บาท", help = if (real > 0 && typed == null) "จากงานจริงของคุณใน 30 วันล่าสุด" else "ใส่ตัวเลขของคุณเอง", ime = ImeAction.Done)
        if (volume > 0) {
            PairRow("ค่าบริการลดลง", baht(saved), strong = true)
            if (saved == price) Text("เท่ากับค่าแพ็กเกจพอดี", style = Type.Sm, color = Palette.Ink2)
            else PairRow(if (saved > price) "หักค่าแพ็กเกจแล้วเหลือเพิ่ม" else "ยังน้อยกว่าค่าแพ็กเกจ", baht(abs(saved - price)))
            if (credits > 0) Text("ยังไม่นับ ${credits.toInt()} เครดิต AI ที่ได้ทุกเดือน", Modifier.padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2)
        } else Text("ใส่ยอดเพื่อดูว่าค่าบริการต่างกันเท่าไร", style = Type.Sm, color = Palette.Ink2)
    }
}
