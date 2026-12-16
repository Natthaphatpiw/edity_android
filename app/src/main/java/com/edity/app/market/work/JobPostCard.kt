package com.edity.app.market.work

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.count
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.design.Avatar
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.market.adRights
import com.edity.app.market.isOpen
import com.edity.app.market.isRush
import com.edity.app.market.pay
import com.edity.app.shared.Facts
import com.edity.app.shared.PlatformMarks

/** One job post on the board: who it is for, what is wanted, and what it pays */
@Composable
internal fun JobCard(job: JobPost, onClick: () -> Unit) {
    EdityCard(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(job.brandName, null, size = 44.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(job.title, style = Type.Lg.medium, maxLines = 3)
                Facts(job.brandName, Labels.marketCategories[job.category], job.goal?.takeIf { it != "organic" }?.let { Labels.jobGoal[it] })
            }
        }
        if (job.isRush || job.featured == true) Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (job.isRush) Tag("งานด่วน", tone = TagTone.Warn)
            if (job.featured == true) Tag("โปรโมต")
        }
        Text(job.body, Modifier.padding(top = 10.dp), style = Type.Sm, color = Palette.N700, maxLines = 2)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PlatformMarks(job.platforms)
            Facts(
                if (job.followerMin > 0) "ผู้ติดตาม ${count(job.followerMin)} ขึ้นไป" else null,
                if (job.creatorsWanted > 1) "รับ ${job.creatorsWanted.whole} คน" else null,
                if (job.sendsProduct) "ส่งสินค้าให้" else null,
                job.sparkAdsDays?.takeIf { it > 0 }?.let(::adRights),
                modifier = Modifier.weight(1f),
            )
        }
        Fill(Modifier.padding(top = 14.dp), PaddingValues(horizontal = 16.dp, vertical = 12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                NumberText(job.pay, Modifier.weight(1f), style = if (job.budgetMax > 0) Type.Xl.semibold else Type.Base.semibold)
                Column(horizontalAlignment = Alignment.End) {
                    if (job.due.isNotEmpty()) Text("ส่งงาน ${thDate(job.due)}", style = Type.Sm)
                    Text(if (!job.isOpen) "ปิดรับแล้ว" else if (job.proposalCount > 0) "${job.proposalCount.whole} ข้อเสนอ" else "ยังไม่มีคนยื่น", style = Type.Sm, color = Palette.Ink2)
                }
            }
        }
    }
}
