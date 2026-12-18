package com.edity.app.market.job

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.format.baht
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.design.ButtonSize
import com.edity.app.design.FormPage
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.PairRow
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SectionHead
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.market.fees
import com.edity.app.market.keptDraft
import com.edity.app.market.order.post
import com.edity.app.market.pct
import com.edity.app.market.work.JobPostCard
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MarketRoute
import com.edity.app.shared.askBeforeLeaving
import kotlinx.coroutines.launch

/**
 * A job, written the way people write a post: the words and the pictures first, then what it pays and the rest behind
 * chips, then how it will look. What is typed here is also the brief that the creator's checklist, the brand's own
 * review and the AI that cuts the clip read later.
 */
@Composable
fun JobNewScreen(route: MarketRoute.JobNew) {
    val nav = LocalNav.current
    var again by rememberSaveable { mutableStateOf(false) }
    val d = keptDraft("job form", { takePostAgain()?.let { again = true; JobForm.from(it) } ?: JobForm() }, { scope, f -> JobDraft(scope, f) }, { it.f })
    val first = remember { d.f }
    val post = action("post job")
    val write = action("write job")
    val scope = rememberCoroutineScope()
    val spots = remember { JobSpot.entries.associateWith { BringIntoViewRequester() } }
    // what is wrong may sit behind a chip that opens only now
    fun show(spot: JobSpot) { scope.launch { repeat(2) { withFrameNanos { } }; spots.getValue(spot).bringIntoView() } }
    val leave = askBeforeLeaving(d.f != first && !post.busy)
    fees()
    // the shop's name may have been set on another page meanwhile
    LaunchedEffect(d) { if (d.employer == null) d.load() }

    FormPage(
        "ลงประกาศงาน", onBack = leave,
        bottom = {
            if (d.most > 0) PairRow("จ่ายสูงสุดรวม", baht(d.most), Modifier.padding(horizontal = 6.dp), strong = true)
            post.error?.let { Notice(it.message, tone = NoticeTone.Bad) }
            PillButton(
                if (post.busy) "กำลังลงประกาศ" else "ลงประกาศ",
                {
                    val bad = d.check()
                    if (bad != null) {
                        Toasts.show("ยังลงประกาศไม่ได้ แก้ช่องที่มีข้อความสีแดงก่อน")
                        show(bad)
                    } else if (d.picturesWait != null) Toasts.show(d.picturesWait.orEmpty())
                    else post.run {
                        val made = d.post()
                        Toasts.show("ลงประกาศแล้ว")
                        Changes.tell("jobs", "employer")
                        nav.replace(MarketRoute.JobDetail(made.id))
                    }
                },
                Modifier.fillMaxWidth(), size = ButtonSize.Large, busy = post.busy,
            )
        },
    ) {
        Text(
            if (again) "ใส่ข้อมูลจากประกาศเดิมไว้ให้แล้ว เมื่อกดลงประกาศจะเป็นประกาศใหม่ ประกาศเดิมไม่เปลี่ยน"
            else "เล่างานครั้งเดียว ครีเอเตอร์ที่สนใจจะยื่นข้อเสนอพร้อมราคาเข้ามา ลงประกาศไม่มีค่าใช้จ่าย",
            Modifier.padding(horizontal = 4.dp), color = Palette.N700,
        )
        JobPostPart(d, spots, { write.run { if (!d.write()) show(JobSpot.Product) } }, write)
        JobFactsPart(d, spots)
        JobMorePart(d, spots)
        SectionHead("โพสต์จะออกมาแบบนี้")
        JobPostCard(d.f.preview(d.employer), preview = true)
        Text("ลงประกาศฟรี มีค่าบริการ ${pct(d.fee)} ตอนคุณรับข้อเสนอและชำระเงินเท่านั้น", Modifier.padding(horizontal = 4.dp), style = Type.Sm, color = Palette.N700)
    }
}
