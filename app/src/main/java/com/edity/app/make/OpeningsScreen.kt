package com.edity.app.make

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import com.edity.app.core.generated.CreatorVideo
import com.edity.app.core.net.Api
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.core.state.retain
import com.edity.app.design.Page
import com.edity.app.design.Segmented
import com.edity.app.design.loaded
import com.edity.app.make.versions.ClipJob
import com.edity.app.make.versions.OpeningsDesk
import com.edity.app.make.versions.OpeningsFilmed
import com.edity.app.make.versions.OpeningsFromClip
import com.edity.app.make.versions.askBeforeStopping
import com.edity.app.nav.MakeRoute
import kotlinx.serialization.Serializable

@Serializable internal class OneVideo(val video: CreatorVideo = CreatorVideo())

/** Three openings for one clip, to find out which one stops people. Every version is a whole clip, saved next to the original */
@Composable
fun OpeningsScreen(route: MakeRoute.Openings) {
    val page = resource("video", route.videoId) { Api.get<OneVideo>("/v1/hub/videos/${route.videoId}").video }
    val job = retain("job") { ClipJob(it) }
    var filmed by rememberSaveable { mutableStateOf(false) }
    val back = askBeforeStopping(job)
    val video = page.data ?: return Page("ทำ 3 แบบเปิด", onRefresh = page::refresh) { loaded(page) { } }
    val desk = OpeningsDesk.of(video)
    LaunchedEffect(desk, Session.user?.id) {
        desk.open()
        // filmed openings that were not finished are what the person came back for
        if (desk.takes != null) filmed = true
    }
    val still = !job.busy && !desk.tool.busy
    val head = @Composable { Segmented(listOf(false to "จากคลิปนี้", true to "ถ่ายช่วงเปิดมาเพิ่ม"), filmed, { if (still) { filmed = it; job.error = null } }, Modifier.alpha(if (still) 1f else 0.5f)) }
    if (filmed) OpeningsFilmed(video, job, desk, back, head) else OpeningsFromClip(video, job, desk, back, head)
}
