package com.edity.app.employer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import com.edity.app.core.AppConfig
import com.edity.app.core.format.baht
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.PaymentCatalog
import com.edity.app.core.generated.PaymentKinds
import com.edity.app.core.generated.UgcPackDef
import com.edity.app.core.generated.UgcPackOrder
import com.edity.app.core.net.Api
import com.edity.app.core.state.Ask
import com.edity.app.core.state.Rows
import com.edity.app.core.state.pages
import com.edity.app.core.state.resource
import com.edity.app.core.upload.text
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.LinkButton
import com.edity.app.design.NumberText
import com.edity.app.design.Page
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.SkeletonRows
import com.edity.app.design.SkyCard
import com.edity.app.design.Space
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.loaded
import com.edity.app.design.medium
import com.edity.app.design.moreRows
import com.edity.app.design.pressRow
import com.edity.app.design.tabular
import com.edity.app.employer.campaign.name
import com.edity.app.hub.kit.clips
import com.edity.app.hub.planner.open
import com.edity.app.market.NumberedLines
import com.edity.app.market.Points
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import kotlinx.serialization.Serializable

@Serializable
private class PackShelf(val packs: List<UgcPackDef> = emptyList(), val items: List<UgcPackOrder> = emptyList(), val total: Double = 0.0, val nextCursor: String? = null)

/** the packs this employer bought, those still without a brief first; with them come the packs that are for sale */
internal suspend fun packsPage(ask: Ask): Rows<UgcPackOrder, List<UgcPackDef>> =
    Api.get<PackShelf>("/v1/employer/packs", *ask.query).let { Rows(it.items, it.total.toInt(), it.nextCursor, it.packs) }

/** clips paid for up front: buy a pack, write one brief, hire until the clips run out */
@Composable
fun PacksScreen() {
    val nav = LocalNav.current
    val shelf = pages("packs", key = UgcPackOrder::id, on = "packs") { packsPage(it) }
    val mode = resource("pay mode") { Api.get<PaymentCatalog>("/v1/payments/catalog") }.data?.mode
    val shut = !AppConfig.now.features.payments || mode == "closed"
    Page("แพ็กคลิปเหมา", onRefresh = { shelf.refresh() }) {
        loaded(shelf, { EdityCard { SkeletonRows(6) } }) { s ->
            val (waiting, started) = s.items.partition { it.campaignId.isNullOrEmpty() }
            fun name(o: UgcPackOrder) = s.extra.firstOrNull { it.id == o.packId }?.name ?: "แพ็กคลิป"
            item("head") { Text("จ่ายครั้งเดียว ได้คลิปไปยิงแอดตามจำนวน เขียนบรีฟเดียวแล้วเลือกครีเอเตอร์เองทุกคลิป", Modifier.padding(horizontal = Space.text), style = Type.Sm, color = Palette.N700) }
            if (waiting.isNotEmpty()) item("ready") {
                SkyCard {
                    waiting.forEachIndexed { i, o ->
                        Column(Modifier.padding(top = if (i > 0) 18.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column {
                                Heading("${name(o)} พร้อมใช้แล้ว")
                                Text("เขียนบรีฟเพื่อเริ่มหาครีเอเตอร์ ซื้อเมื่อ ${thDate(o.createdAt)}", style = Type.Sm, color = Palette.N700)
                            }
                            PillButton("เขียนบรีฟ", { nav.open(EmployerRoute.CampaignNew(o.id)) }, kind = if (i == 0) ButtonKind.Ink else ButtonKind.Line)
                        }
                    }
                }
            }
            if (started.isNotEmpty()) item("used") {
                EdityCard {
                    CardHead("แพ็กที่ใช้อยู่ ${s.total - waiting.size}")
                    started.forEachIndexed { i, o ->
                        if (i > 0) Hairline()
                        Column(Modifier.fillMaxWidth().pressRow(label = "เปิดแคมเปญ") { nav.open(EmployerRoute.Campaign(o.campaignId.orEmpty())) }.padding(vertical = 13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(name(o), Modifier.weight(1f).alignByBaseline(), style = Type.Base.medium)
                                Text("ซื้อเมื่อ ${thDate(o.createdAt)}", Modifier.alignByBaseline(), style = Type.Sm, color = Palette.Ink2)
                            }
                            Text("ใช้ไป ${o.clipsUsed.toInt()} จาก ${o.clipsTotal.toInt()} คลิป", style = Type.Sm.tabular, color = Palette.Ink2)
                            ProgressBar((o.clipsUsed / o.clipsTotal.coerceAtLeast(1.0)).toFloat(), label = "คลิปที่ใช้ไป")
                        }
                    }
                }
            }
            moreRows(shelf)
            s.extra.forEachIndexed { i, p ->
                item(p.id) {
                    EdityCard {
                        CardHead(p.name)
                        FlowRow(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                            NumberText(baht(p.priceThb), style = Type.Xl3)
                            Text("ตกคลิปละ ${baht(p.perClipThb)}", style = Type.Base.tabular, color = Palette.Ink2)
                        }
                        Points(p.includes)
                        Text("ครีเอเตอร์ได้รับข้อเสนอคลิปละ ${baht(p.creatorThb)}", Modifier.padding(top = 12.dp), style = Type.Sm.tabular, color = Palette.Ink2)
                        if (!shut) PillButton("ซื้อ ${p.clips.toInt()} คลิป", { nav.open(MarketRoute.Checkout(PaymentKinds.UGC_PACK, p.id)) }, Modifier.fillMaxWidth().padding(top = 16.dp), kind = if (waiting.isEmpty() && i == 0) ButtonKind.Ink else ButtonKind.Line, size = ButtonSize.Large)
                    }
                }
            }
            item("foot") {
                Column(Modifier.padding(horizontal = Space.text)) {
                    Text(if (shut) "ตอนนี้ยังไม่เปิดรับชำระเงิน ระหว่างนี้สร้างแคมเปญแบบปกติได้" else "ได้ไฟล์คลิปไปใช้เอง ไม่รวมการโพสต์ลงช่องของครีเอเตอร์ ราคานี้รวมค่าบริการแล้ว ไม่ใช่รายเดือน", style = Type.Sm, color = Palette.Ink2)
                    if (shut) LinkButton("สร้างแคมเปญ", { nav.open(EmployerRoute.CampaignNew()) }, Modifier.offset(x = (-8).dp))
                }
            }
            item("how") {
                EdityCard {
                    CardHead("ซื้อแล้วเกิดอะไรขึ้น")
                    NumberedLines(listOf("เขียนบรีฟเดียว ใช้กับทุกคลิปในแพ็ก", "ชวนครีเอเตอร์ หรือเปิดรับสมัคร แล้วกดจ้างคนที่ชอบ ทีละคลิป", "ตรวจร่างทุกคลิปก่อนรับไฟล์ ถ้างานถูกยกเลิก คลิปนั้นกลับเข้าแพ็ก"), Modifier.padding(top = 10.dp), style = Type.Base)
                }
            }
        }
    }
}
