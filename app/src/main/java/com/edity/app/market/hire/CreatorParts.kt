package com.edity.app.market.hire

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.format.count
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.CreatorProfile
import com.edity.app.core.generated.Labels
import com.edity.app.core.media.openLink
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.Duo
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.Hairline
import com.edity.app.design.LinkButton
import com.edity.app.design.NumberText
import com.edity.app.design.OptionCard
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.PlatformIcon
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.market.Fact
import com.edity.app.market.PersonName
import com.edity.app.market.top
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.safety.REMOVED
import com.edity.app.safety.removed
import com.edity.app.shared.Facts
import com.edity.app.shared.RatingText
import com.edity.app.shared.isSecureLink
import java.util.Locale

@Composable
internal fun CreatorPerson(c: CreatorProfile) {
    EdityCard {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(c.name, c.avatar, size = 84.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                PersonName(c.name, c.verified, c.demo, style = Type.Xl)
                Facts("@${c.handle}", c.city, Labels.levelLabel[c.level])
                Text("เข้าร่วม ${thDate(c.joinedAt)}", style = Type.Sm, color = Palette.Ink2)
            }
        }
        if (c.tagline.isNotEmpty()) Text(c.tagline, Modifier.padding(top = 16.dp), style = Type.Lg.medium)
        if (c.bio.isNotEmpty()) SelectionContainer(Modifier.padding(top = if (c.tagline.isEmpty()) 16.dp else 4.dp)) { Text(c.bio) }
        Numbers(c, Modifier.padding(top = 16.dp))
        val a = c.audience
        val about = listOf(
            "หมวด" to c.categories.mapNotNull { Labels.marketCategories[it] },
            "สไตล์คลิป" to c.styles.mapNotNull { Labels.contentStyles[it] },
            "รับงานแบบ" to c.dealTypes.mapNotNull { Labels.dealTypes[it] },
            "คนดู" to listOfNotNull(a.femalePct?.let { "ผู้หญิง ${it.whole}%" }, a.ages?.ifEmpty { null }?.let { "อายุ ${it.joinToString(", ")} ปี" }, a.note?.ifEmpty { null }),
        ).filter { it.second.isNotEmpty() }
        if (about.isNotEmpty()) Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { about.forEach { (name, all) -> Fact(name, all.joinToString(", ")) } }
    }
}

/** what an employer compares first, the biggest channel leading */
@Composable
private fun Numbers(c: CreatorProfile, modifier: Modifier) {
    val top = c.platforms.top?.takeIf { it.followers > 0 }
    Fill(modifier, PaddingValues(horizontal = 16.dp, vertical = 10.dp)) {
        if (top != null) {
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PlatformIcon(top.platform, size = 18.dp)
                Text("ผู้ติดตาม ${Labels.platforms[top.platform].orEmpty()}", Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
                NumberText(count(top.followers), style = Type.Xl2.semibold)
            }
            if (top.avgViews > 0) PairRow("ยอดดูเฉลี่ยต่อคลิป", count(top.avgViews))
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
            Text("รีวิวจากผู้จ้าง", Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
            RatingText(c.rating, c.reviewCount)
        }
    }
}

/** what they sell, from how much, and the way on */
@Composable
internal fun CreatorServices(p: CreatorPage, picked: String?, onPick: (String) -> Unit, onPackages: () -> Unit) {
    val nav = LocalNav.current
    EdityCard {
        CardHead("บริการ")
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(9.dp).background(if (p.closed) Palette.N400 else if (p.creator.availability == "limited") Palette.Warn else Palette.Good, Corner.pill))
            Text(Labels.availability[p.creator.availability].orEmpty(), Modifier.weight(1f), style = Type.Sm.medium)
            if (p.rate > 0) {
                Text("เริ่มต้น", style = Type.Sm, color = Palette.Ink2)
                NumberText(baht(p.rate), style = Type.Xl.semibold)
                Text("ต่อคลิป", style = Type.Sm, color = Palette.Ink2)
            } else Text("ยังไม่ระบุราคา", style = Type.Sm, color = Palette.Ink2)
        }
        if (p.services.isEmpty()) {
            Text("ยังไม่ได้ลงบริการ ถ้าอยากร่วมงานกับครีเอเตอร์คนนี้ ลงประกาศงานแล้วรอข้อเสนอได้", Modifier.padding(top = 10.dp, bottom = 12.dp), style = Type.Sm, color = Palette.Ink2)
            PillButton("ลงประกาศงาน", { nav.open(MarketRoute.JobNew()) }, kind = ButtonKind.Line)
            return@EdityCard
        }
        Column(Modifier.padding(vertical = 14.dp).selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            p.services.forEach { s ->
                OptionCard(s.title, s.id == picked, { onPick(s.id) }, text = if (s.removed) REMOVED else if (s.reviewCount > 0) "${String.format(Locale.US, "%.1f", s.rating)} ดาว จาก ${s.reviewCount.whole} รีวิว" else "ยังไม่มีรีวิว", foot = "เริ่มต้น ${baht(s.startingPrice)}")
            }
        }
        // the button at the foot is gone then
        if (p.closed || p.mine) PillButton("ดูแพ็กเกจ", onPackages, Modifier.padding(bottom = 14.dp), kind = ButtonKind.Line)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Duo(DuoIcon.Shield, size = 20.dp)
            Text("เงินพักไว้ที่ Safe Pay จนคุณอนุมัติงานและเห็นโพสต์จริง", Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
        }
    }
}

@Composable
internal fun CreatorChannels(c: CreatorProfile) {
    val context = LocalContext.current
    EdityCard {
        CardHead("ช่องทาง")
        c.platforms.forEachIndexed { i, p ->
            if (i > 0) Hairline()
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                PlatformIcon(p.platform, size = 24.dp)
                Column(Modifier.weight(1f)) {
                    Text(Labels.platforms[p.platform].orEmpty(), style = Type.Base.medium)
                    Facts("${count(p.followers)} ผู้ติดตาม", if (p.avgViews > 0) "ดูเฉลี่ย ${count(p.avgViews)}" else null)
                }
                p.url?.takeIf { it.isSecureLink }?.let { url -> LinkButton("เปิดช่อง", { if (!context.openLink(url)) Toasts.show("เปิดลิงก์นี้ไม่ได้") }) }
            }
        }
        if (!c.demo) Text("ตัวเลขผู้ติดตามและคนดูเป็นข้อมูลที่ครีเอเตอร์กรอกเอง เปิดช่องจริงเพื่อตรวจได้", Modifier.padding(top = 4.dp), style = Type.Sm, color = Palette.Ink2)
    }
}
