package com.edity.app.make.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.thDate
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.core.net.Paged
import com.edity.app.core.state.Resource
import com.edity.app.design.Avatar
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.EmptyState
import com.edity.app.design.Hairline
import com.edity.app.design.Loaded
import com.edity.app.design.MoreLink
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.SectionHead
import com.edity.app.design.SideScroll
import com.edity.app.design.Skeleton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Tag
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.pressRow
import com.edity.app.design.semibold
import com.edity.app.design.windowWidthDp
import com.edity.app.market.pay
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.Facts

@Composable
internal fun NewJobs(jobs: Resource<Paged<JobPost>>) {
    val nav = LocalNav.current
    Column {
        SectionHead("งานใหม่จากแบรนด์") { MoreLink({ nav.open(MarketRoute.Work()) }) }
        Loaded(jobs, skeleton = { Skeleton(Modifier.padding(top = 4.dp).fillMaxWidth().height(132.dp)) }) { data ->
            if (data.items.isEmpty()) EdityCard { EmptyState("ยังไม่มีประกาศที่เปิดรับตอนนี้") }
            else SideScroll { items(data.items.take(6), key = { it.id }) { job -> JobCard(job) { nav.open(MarketRoute.JobDetail(job.id)) } } }
        }
    }
}

/** the same on a wide page, where they stand beside the creators: one card, a line for each */
@Composable
internal fun NewJobsCard(jobs: Resource<Paged<JobPost>>) {
    val nav = LocalNav.current
    // beside the title the price would take half of its room
    val roomy = windowWidthDp >= 1080 && LocalDensity.current.fontScale < 1.3f
    EdityCard {
        CardHead("งานใหม่จากแบรนด์") { MoreLink({ nav.open(MarketRoute.Work()) }) }
        Loaded(jobs, Modifier.padding(top = 2.dp), skeleton = { SkeletonRows(4) }) { data ->
            if (data.items.isEmpty()) EmptyState("ยังไม่มีประกาศที่เปิดรับตอนนี้")
            data.items.take(5).forEachIndexed { i, job ->
                if (i > 0) Hairline()
                Row(
                    Modifier.fillMaxWidth().pressRow { nav.open(MarketRoute.JobDetail(job.id)) }.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    val pay = @Composable { NumberText(job.pay, style = if (job.budgetMax > 0) Type.Lg.semibold else Type.Sm.semibold) }
                    Avatar(job.brandName, null)
                    Column(Modifier.weight(1f)) {
                        Text(job.title, style = Type.Base.medium, maxLines = 2)
                        Facts(job.brandName, if (job.due.isNotEmpty()) "ส่ง ${thDate(job.due)}" else null)
                        if (!roomy) pay()
                    }
                    if (roomy) pay()
                }
            }
        }
    }
}

@Composable
private fun JobCard(job: JobPost, onClick: () -> Unit) {
    EdityCard(Modifier.width(264.dp), onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(job.brandName, Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2, maxLines = 1)
            Labels.marketCategories[job.category]?.let { Tag(it.substringBefore('/')) }
        }
        Text(job.title, Modifier.padding(top = 6.dp), style = Type.Base.medium, minLines = 2, maxLines = 2)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            NumberText(job.pay, Modifier.weight(1f), style = if (job.budgetMax > 0) Type.Lg.semibold else Type.Sm.semibold)
            if (job.due.isNotEmpty()) Text("ส่ง ${thDate(job.due)}", style = Type.Sm, color = Palette.Ink2)
        }
    }
}
