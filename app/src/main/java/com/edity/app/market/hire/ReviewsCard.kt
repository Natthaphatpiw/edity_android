package com.edity.app.market.hire

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.OrderReview
import com.edity.app.core.generated.OrderReviewScores
import com.edity.app.core.state.Rows
import com.edity.app.core.state.page
import com.edity.app.core.state.pagesAfter
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.Hairline
import com.edity.app.design.MoreRows
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.market.Stars
import com.edity.app.safety.RemovedNote
import com.edity.app.safety.ReportFlag
import com.edity.app.safety.Reportable
import com.edity.app.safety.removed
import java.util.Locale

private val Sides = listOf<Pair<String, (OrderReviewScores) -> Double>>("ตอบไว" to { it.response }, "บริการ" to { it.service }, "ฝีมือ" to { it.skill }, "คุ้มราคา" to { it.value })
private const val First = 4

/**
 * What people who hired this creator said. [first] is the page that came with the screen, the rest is read when somebody
 * asks for all of them. [scores] adds the averages over every review, one for each side of the work.
 */
@Composable
internal fun ReviewsCard(creatorId: String, first: Rows<OrderReview, Unit>, scores: OrderReviewScores? = null) {
    var all by rememberSaveable { mutableStateOf(false) }
    val list = pagesAfter("reviews", creatorId, first = first, key = OrderReview::id) { page<OrderReview>(it, "/v1/market/creators/$creatorId/reviews") }
    val reviews = list.items
    EdityCard {
        CardHead("รีวิวล่าสุด")
        if (reviews.isEmpty()) return@EdityCard Text("ยังไม่มีรีวิว รีวิวมาจากนายจ้างที่จ้างผ่าน Edity และงานจบแล้วเท่านั้น", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Ink2)
        if (scores != null) Fill(Modifier.padding(top = 12.dp, bottom = 4.dp), PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
            Sides.forEach { (name, side) ->
                val v = side(scores)
                Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(name, Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
                    Stars(v)
                    NumberText(String.format(Locale.US, "%.1f", v), Modifier.clearAndSetSemantics { }, style = Type.Sm.semibold)
                }
            }
        }
        (if (all) reviews else reviews.take(First)).forEachIndexed { i, r ->
            if (i > 0) Hairline()
            Box {
                Column(Modifier.semantics(mergeDescendants = true) {}.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.padding(end = if (r.removed) 0.dp else 34.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(r.buyerName, Modifier.weight(1f, fill = false), style = Type.Base.medium, maxLines = 1)
                        Stars(r.rating, size = 13.dp)
                        Spacer(Modifier.weight(0.01f))
                        Text(thDate(r.at), style = Type.Sm, color = Palette.Ink2)
                    }
                    if (r.text.isNotEmpty()) Text(r.text, color = if (r.removed) Palette.Ink2 else Palette.Ink)
                    if (r.removed) RemovedNote("review", Modifier.padding(top = 4.dp))
                }
                if (!r.removed) ReportFlag(Reportable("review", r.id, r.text.ifEmpty { "รีวิวของ ${r.buyerName}" }), "รายงานรีวิวของ ${r.buyerName}", Modifier.align(Alignment.TopEnd).offset(x = 14.dp))
            }
        }
        if (all) MoreRows(list)
        else if (list.total > First) PillButton("ดูรีวิวทั้งหมด ${list.total} รายการ", { all = true }, kind = ButtonKind.Line)
    }
}
