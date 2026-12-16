package com.edity.app.hub.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.PlanIds
import com.edity.app.core.generated.ScriptData
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.net.json
import com.edity.app.core.session.Session
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipFlow
import com.edity.app.design.EdityCard
import com.edity.app.design.EdityTextField
import com.edity.app.design.FormPage
import com.edity.app.design.Labelled
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Spinner
import com.edity.app.design.Text
import com.edity.app.design.TextArea
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.shared.CallError
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** what the script should be about */
@Serializable
data class ScriptWish(val product: String = "", val points: String = "", val avoid: String = "", val goal: String = Goals[0].first, val seconds: Int = 45) {
    companion object {
        val Goals = listOf(
            "รีวิวสินค้า TikTok Shop ชวนกดตะกร้า" to "รีวิวปักตะกร้า",
            "คลิป UGC สำหรับยิงแอด เน้นหยุดคนดูใน 3 วินาทีแรก" to "คลิปยิงแอด",
            "เล่าประสบการณ์ใช้จริง ไม่ขายตรง" to "เล่าให้ฟัง",
            "คลิปไลฟ์สไตล์สำหรับ Lemon8 อ่านง่าย" to "Lemon8",
        )
        val Lengths = listOf(30 to "30 วินาที", 45 to "45 วินาที", 60 to "1 นาที", 90 to "1 นาทีครึ่ง")
    }
}

@Serializable
private data class ScriptAnswer(val script: ScriptData)

/** [back] goes to the script that is there already */
@Composable
internal fun ScriptWishPage(wish: ScriptWish, onWish: (ScriptWish) -> Unit, back: (() -> Unit)?, onBack: () -> Unit, done: (ScriptData) -> Unit) {
    val scope = rememberCoroutineScope()
    var work by remember { mutableStateOf<Job?>(null) }
    var failure by remember { mutableStateOf<ApiException?>(null) }
    // a goal kept with an old script that is not in the list stays pickable
    val goals = remember(wish.goal) { ScriptWish.Goals + if (ScriptWish.Goals.any { it.first == wish.goal }) emptyList() else listOf(wish.goal to wish.goal) }
    val finish by rememberUpdatedState(done)

    fun write() {
        failure = null
        work = scope.launch {
            try {
                val body = json("product" to wish.product.trim(), "sellingPoints" to wish.points.trim(), "avoid" to wish.avoid.trim(), "goal" to wish.goal, "durationSec" to wish.seconds)
                val script = Api.post<ScriptAnswer>("/v1/ai-tools/script", body, timeout = 90).script
                Session.refreshCredits()
                finish(script)
            } catch (e: ApiException) { failure = e }
            work = null
        }
    }

    val busy = work != null
    FormPage(
        "เขียนสคริปต์", sub = "ได้ช่วงเปิด 3 แบบ บทพูดทีละช่วง และคำที่ควรเลี่ยง", onBack = onBack,
        bottom = {
            CallError(failure)
            if (busy) Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Spinner()
                Text("กำลังเขียนบท ใช้เวลาไม่ถึงนาที", Modifier.weight(1f), style = Type.Row.medium)
                PillButton("ยกเลิก", { work?.cancel(); work = null }, kind = ButtonKind.Line)
            } else {
                Text(if (Session.user?.plan == PlanIds.PRO) "ใช้ราว 1 เครดิต เขียนได้ไม่จำกัดครั้ง" else "ใช้ราว 1 เครดิต แพ็กเกจฟรีเขียนได้เดือนละ 3 ครั้ง", style = Type.Sm, color = Palette.Ink2)
                PillButton("เขียนสคริปต์", ::write, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = wish.product.trim().length >= 2)
                if (back != null) PillButton("กลับไปบทเดิม", back, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            }
        },
    ) {
        EdityCard(Modifier.alpha(if (busy) 0.5f else 1f)) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                EdityTextField(wish.product, { onWish(wish.copy(product = it)) }, label = "สินค้าหรือเรื่องที่จะพูด", placeholder = "เช่น กันแดดเนื้อเจล SPF50", enabled = !busy, maxLength = 160)
                TextArea(wish.points, { onWish(wish.copy(points = it)) }, label = "จุดเด่นหรือบรีฟจากแบรนด์", placeholder = "ไม่บังคับ", help = "ใส่ราคา โปรโมชัน และสิ่งที่ต้องพูด Edity จะไม่แต่งข้อมูลเพิ่ม", enabled = !busy, minLines = 3, maxLines = 8, maxLength = 600)
                EdityTextField(wish.avoid, { onWish(wish.copy(avoid = it)) }, label = "เรื่องที่ห้ามพูด", placeholder = "เช่น ชื่อคู่แข่ง คำว่าขาว", enabled = !busy, maxLength = 600)
                Labelled("แนวคลิป") { ChipFlow(goals, { it == wish.goal }, { onWish(wish.copy(goal = it)) }, enabled = { !busy }) }
                Labelled("ความยาว") { ChipFlow(ScriptWish.Lengths, { it == wish.seconds }, { onWish(wish.copy(seconds = it)) }, enabled = { !busy }) }
            }
        }
    }
}
