package com.edity.app.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.design.Avatar
import com.edity.app.design.CardHead
import com.edity.app.design.Corner
import com.edity.app.design.DuoIcon
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.Hairline
import com.edity.app.design.Heading
import com.edity.app.design.ListRow
import com.edity.app.design.MoreLink
import com.edity.app.design.NetImage
import com.edity.app.design.NumberText
import com.edity.app.design.PairRow
import com.edity.app.design.PlatformIcon
import com.edity.app.design.SampleTag
import com.edity.app.design.SideScroll
import com.edity.app.design.SkyCard
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.VerifiedName
import com.edity.app.design.medium
import com.edity.app.design.semibold

fun LazyListScope.surfaces() {
    item {
        EdityCard {
            CardHead("รายการ") { MoreLink({}) }
            ListRow("แพลนเนอร์", sub = "ลงวันถ่ายและวันโพสต์", icon = DuoIcon.Calendar, onClick = {})
            Hairline()
            ListRow("คลังวิดีโอ", icon = DuoIcon.Folder, value = "1.2 GB", onClick = {})
            Hairline()
            ListRow("ออเดอร์", icon = DuoIcon.Receipt, badge = 2, onClick = {})
            Hairline()
            ListRow("ข้อมูลอย่างเดียว", sub = "ไม่มีลูกศร", value = "฿3,500")
        }
    }
    item {
        EdityCard {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar("มายด์ รีวิวทุกอย่าง", null)
                Column(Modifier.weight(1f)) { VerifiedName("มายด์ รีวิวทุกอย่าง", true); Text("บิวตี้", style = Type.Sm) }
                SampleTag()
            }
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TagTone.entries.forEach { Tag(it.name, tone = it) }
                listOf("tiktok", "instagram", "youtube", "facebook", "lemon8", "shopee", "x").forEach { PlatformIcon(it, named = true) }
            }
            Fill(Modifier.padding(top = 12.dp)) {
                PairRow("ค่าจ้าง", "฿3,500")
                PairRow("ค่าบริการ 5%", "฿175")
                PairRow("รวม", "฿3,675", strong = true)
            }
        }
    }
    item {
        SkyCard {
            Text("Safe Pay พักเงินอยู่", style = Type.Sm)
            NumberText("฿12,600", style = Type.Xl3)
        }
    }
    item {
        SideScroll {
            items(4) { i -> EdityCard(Modifier.width(220.dp), onClick = {}) { Text("การ์ด ${i + 1}", style = Type.Base.medium); Text("เลื่อนไปด้านข้างได้", style = Type.Sm) } }
        }
    }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NetImage("/brand/tpl/full.jpg", Modifier.size(100.dp, 150.dp), shape = Corner.field)
            NetImage("/brand/tpl/none.jpg", Modifier.size(100.dp, 150.dp), shape = Corner.field)
            NetImage(null, Modifier.width(60.dp).height(150.dp), shape = Corner.field)
        }
    }
    item {
        EdityCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Heading("ที่นี้ กู้ ปั่น ฐูญุ์ Xl3", style = Type.Xl3)
                Heading("ที่นี้ กู้ ปั่น ฐูญุ์ Xl2", style = Type.Xl2)
                Heading("ที่นี้ กู้ ปั่น ฐูญุ์ Xl")
                Text("ที่นี้ กู้ ปั่น ฐูญุ์ Lg", style = Type.Lg.semibold)
                Text("ที่นี้ กู้ ปั่น ฐูญุ์ Base")
                Text("ที่นี้ กู้ ปั่น ฐูญุ์ Sm", style = Type.Sm)
                Text("ที่นี้ กู้ ปั่น ฐูญุ์ Xs", style = Type.Xs)
            }
        }
    }
}
