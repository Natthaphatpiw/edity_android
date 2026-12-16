package com.edity.app.market.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.count
import com.edity.app.core.format.number
import com.edity.app.core.format.whole
import com.edity.app.core.generated.Labels
import com.edity.app.core.generated.MediaKitConfig
import com.edity.app.core.generated.PublicMediaKit
import com.edity.app.design.Corner
import com.edity.app.design.Heading
import com.edity.app.design.LocalKitTheme
import com.edity.app.design.NetImage
import com.edity.app.design.NumberText
import com.edity.app.design.SampleTag
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.shared.Facts
import java.util.Locale

private class Figure(val number: String, val label: String, val note: String? = null)

/** who this is, in their own words, and the numbers that are known */
@Composable
internal fun KitHeader(kit: PublicMediaKit, config: MediaKitConfig) {
    val theme = LocalKitTheme.current
    val cr = kit.creator
    KitBlock(null) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (cr.avatar.isNullOrEmpty()) Box(Modifier.size(80.dp).background(theme.accent, Corner.pill).clearAndSetSemantics { }, contentAlignment = Alignment.Center) { Text(cr.name.take(1), style = Type.Xl3, color = theme.onAccent) }
            else NetImage(cr.avatar, Modifier.size(80.dp), shape = Corner.pill, fill = theme.plate)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Heading(cr.name, style = Type.Xl2)
                Facts("@${cr.handle}", cr.city, color = theme.soft)
                if (cr.demo) SampleTag()
            }
        }
        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val line = config.headline.ifEmpty { cr.tagline }
            if (line.isNotEmpty()) Text(line, style = Type.Lg.medium)
            if (cr.categories.isNotEmpty()) Text(cr.categories.mapNotNull { Labels.marketCategories[it] }.joinToString(", "), style = Type.Sm, color = theme.soft)
            if (cr.verified) Text("ยืนยันตัวตนกับ Edity แล้ว", style = Type.Sm, color = theme.soft)
        }
        val figures = if (config.showStats) figures(kit) else emptyList()
        if (figures.isNotEmpty()) {
            KitLine(Modifier.padding(vertical = 14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                figures.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        pair.forEach { f ->
                            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                                NumberText(f.number, style = Type.Xl2)
                                Text(f.label, style = Type.Sm, color = theme.soft)
                                if (f.note != null) Text(f.note, style = Type.Xs, color = theme.soft)
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun figures(kit: PublicMediaKit): List<Figure> {
    val cr = kit.creator
    return listOfNotNull(
        if (kit.totalFollowers > 0) Figure(count(kit.totalFollowers), "ผู้ติดตาม", if (cr.platforms.size > 1) "รวม ${cr.platforms.size} ช่องทาง" else null) else null,
        if (kit.avgViewsComputed > 0) Figure(count(kit.avgViewsComputed), "ยอดดูเฉลี่ยต่อคลิป", if (kit.avgViewsFrom == "posts") "เฉลี่ยจากโพสต์จริง ${kit.postsCounted.whole} คลิป" else "ตามที่ครีเอเตอร์แจ้ง") else null,
        if (cr.completedOrders > 0) Figure(cr.completedOrders.whole, "งานที่จบบน Edity", if (cr.completedOrders >= 3) "ส่งตรงเวลา ${cr.onTimePct.whole}%" else null) else null,
        if (cr.reviewCount > 0) Figure(String.format(Locale.US, "%.1f", cr.rating), "คะแนนจากลูกค้า", "${cr.reviewCount.whole} รีวิว") else null,
    )
}
