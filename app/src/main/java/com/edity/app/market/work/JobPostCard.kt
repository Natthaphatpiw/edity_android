package com.edity.app.market.work

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.ago
import com.edity.app.core.format.count
import com.edity.app.core.format.number
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.generated.JobPost
import com.edity.app.core.generated.Labels
import com.edity.app.core.session.Session
import com.edity.app.design.Avatar
import com.edity.app.design.ButtonKind
import com.edity.app.design.EdityCard
import com.edity.app.design.Fill
import com.edity.app.design.Glyph
import com.edity.app.design.Icon
import com.edity.app.design.LinkButton
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Tag
import com.edity.app.design.TagTone
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.VerifiedName
import com.edity.app.design.medium
import com.edity.app.design.semibold
import com.edity.app.design.tabular
import com.edity.app.market.adRights
import com.edity.app.market.isOpen
import com.edity.app.market.isRush
import com.edity.app.market.pay
import com.edity.app.safety.OtherPerson
import com.edity.app.safety.Reportable
import com.edity.app.safety.SafetyMenu
import com.edity.app.safety.pastEdge
import com.edity.app.shared.Facts
import com.edity.app.shared.Photos
import com.edity.app.shared.PlatformMarks
import com.edity.app.shared.ShareLink

/** the name a post goes out under */
internal val JobPost.poster get() = employer?.name?.ifBlank { null } ?: brandName

/**
 * A job as a post in a feed: who is hiring and when, the words as they were written, the pictures, then what it pays
 * and how to answer. [preview]: the same card while the post is being written, where nothing can be pressed.
 */
@Composable
internal fun JobPostCard(job: JobPost, onOpen: () -> Unit = {}, onAnswer: () -> Unit = {}, onBlocked: () -> Unit = {}, preview: Boolean = false) {
    val own = Session.user?.id == job.ownerId
    EdityCard(onClick = if (preview) null else onOpen, padding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp)) {
        PosterLine(job, time = if (preview) "เมื่อครู่" else ago(job.createdAt)) {
            if (!preview && !own) SafetyMenu(Reportable("job", job.id, job.title), "รายงานประกาศนี้", OtherPerson(job.ownerId, job.poster), Modifier.pastEdge(), raised = false, onBlocked = onBlocked)
        }
        if (job.featured == true || job.isRush) Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (job.featured == true) Tag("โปรโมต")
            if (job.isRush) Tag("งานด่วน", tone = TagTone.Warn)
        }
        Text(job.title, Modifier.padding(top = 12.dp), style = Type.Lg.semibold)
        PostText(job.body, Modifier.padding(top = 4.dp))
        Photos(job.images, job.title, Modifier.padding(top = 12.dp), still = preview)
        JobFacts(job, preview, Modifier.padding(top = 14.dp))
        if (!preview) Foot(job, own, onOpen, onAnswer)
    }
}

/** who posted it, when, and in which line of business */
@Composable
internal fun PosterLine(job: JobPost, time: String, modifier: Modifier = Modifier, action: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(job.poster, job.employer?.logo, size = 44.dp)
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) { }) {
            VerifiedName(job.poster, job.employer?.verified == true)
            Facts(time, Labels.marketCategories[job.category], job.goal?.takeIf { it != "organic" }?.let { Labels.jobGoal[it] })
        }
        action()
    }
}

private const val Lines = 4

/** the poster's own line breaks, four lines of them until asked for the rest */
@Composable
private fun PostText(text: String, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    val measure = rememberTextMeasurer(2)
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val wide = constraints.maxWidth
        // known before it is drawn, so the feed does not jump
        val cut = remember(text, wide, measure) { measure.measure(text, Type.Base.copy(lineBreak = LineBreak.Paragraph), constraints = Constraints(maxWidth = wide)).lineCount > Lines }
        Column {
            Text(text, color = Palette.N700, maxLines = if (open) Int.MAX_VALUE else Lines)
            if (cut && !open) LinkButton("ดูเพิ่มเติม", { open = true }, Modifier.offset(x = (-8).dp), style = Type.Base.medium)
        }
    }
}

/** what it pays and what it asks, two by two; one by one when the letters are large */
@Composable
private fun JobFacts(job: JobPost, preview: Boolean, modifier: Modifier = Modifier) = Fill(modifier, PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
    val pays = job.budgetMax > 0
    val rest = listOfNotNull<Pair<String, @Composable () -> Unit>>(
        job.due.ifEmpty { null }?.let { "ส่งงานภายใน" to { FactText(thDate(it)) } },
        "รับ" to { FactText("${job.creatorsWanted.coerceAtLeast(1.0).whole} คน") },
        if (job.followerMin > 0) "ผู้ติดตาม" to { FactText("${count(job.followerMin)} ขึ้นไป") } else null,
        if (job.sendsProduct) "สินค้า" to { FactText("ร้านส่งให้") } else null,
        job.sparkAdsDays?.takeIf { it > 0 }?.let { "ยิงแอด" to { FactText(adRights(it)) } },
        "ลงที่" to { PlatformMarks(job.platforms, Modifier.heightIn(min = 24.dp)) },
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        JobFact(if (job.dealType == "retainer") Labels.dealTypes["retainer"].orEmpty() else if (job.creatorsWanted > 1) "งบต่อคน" else "งบ") {
            // a post still being written has no budget yet, which is not the same as none
            val open = preview && !pays && job.dealType in listOf("paid", "retainer")
            NumberText(if (open) "ยังไม่ได้ใส่" else job.pay, style = if (pays) Type.Lg.semibold else Type.Base)
        }
        val across = if (LocalDensity.current.fontScale > 1.5f) 1 else 2
        rest.chunked(across).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { (name, value) -> JobFact(name, Modifier.weight(1f), value) }
                if (row.size < across) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun FactText(text: String) = Text(text, style = Type.Base.tabular)

@Composable
private fun JobFact(name: String, modifier: Modifier = Modifier, value: @Composable () -> Unit) = Column(modifier.semantics(mergeDescendants = true) { }) {
    Text(name, style = Type.Xs, color = Palette.Ink2)
    value()
}

/** how many answered, sending it on, and the creator's own answer */
@Composable
private fun Foot(job: JobPost, own: Boolean, onOpen: () -> Unit, onAnswer: () -> Unit) {
    val n = job.proposalCount
    val words = if (!job.isOpen) "ปิดรับแล้ว" else if (n > 0) "${number(n)} คนยื่นข้อเสนอ" else "ยังไม่มีคนยื่น"

    @Composable
    fun Answer(modifier: Modifier = Modifier) = when {
        own -> PillButton("ดูข้อเสนอ", onOpen, modifier, kind = ButtonKind.Line)
        job.applied == true -> Row(modifier.heightIn(min = 48.dp).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Glyph.Check, size = 18.dp, tint = Palette.Good, weight = 2.6f)
            Text("ยื่นแล้ว", style = Type.Sm.medium, color = Palette.Good)
        }
        job.isOpen -> PillButton("ยื่นข้อเสนอ", onAnswer, modifier, kind = ButtonKind.Line)
        else -> Unit
    }

    val large = LocalDensity.current.fontScale > 1.4f
    Column(Modifier.padding(top = 10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(words, Modifier.weight(1f), style = Type.Sm.tabular, color = Palette.Ink2)
            ShareLink("/jobs/${job.id}", job.title)
            if (!large) Answer()
        }
        if (large) Answer(Modifier.padding(top = 8.dp).fillMaxWidth())
    }
}
