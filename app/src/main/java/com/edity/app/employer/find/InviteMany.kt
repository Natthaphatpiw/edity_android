package com.edity.app.employer.find

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.Campaign
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.net.Api
import com.edity.app.core.net.Paged
import com.edity.app.core.net.json
import com.edity.app.core.state.Changes
import com.edity.app.core.state.action
import com.edity.app.core.state.resource
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonSize
import com.edity.app.design.ChipFlow
import com.edity.app.design.Labelled
import com.edity.app.design.Loaded
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Text
import com.edity.app.employer.PlanLimit
import com.edity.app.employer.campaign.ended
import com.edity.app.employer.campaign.name
import com.edity.app.hub.planner.open
import com.edity.app.nav.EmployerRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Route
import com.edity.app.shared.CallError
import com.edity.app.shared.PickField
import kotlinx.serialization.Serializable

@Serializable
internal data class InvitedAnswer(val invited: Double = 0.0)

private class InviteDone(val campaign: String, val invited: Int, val missed: Int)

/** invites several of the matched creators to a running campaign in one go */
@Composable
internal fun InviteMany(open: Boolean, onClose: () -> Unit, creators: List<CreatorCard>) {
    val nav = LocalNav.current
    val list = if (open) resource("my campaigns", on = "campaigns") { Api.get<Paged<Campaign>>("/v1/employer/campaigns") } else null
    val campaigns = list?.data?.items?.filter { !it.ended }
    var target by rememberSaveable { mutableStateOf("") }
    var picked by rememberSaveable(creators.map { it.id }) { mutableStateOf(creators.map { it.id }) }
    var done by remember { mutableStateOf<InviteDone?>(null) }
    val send = action("invite many")
    val to = target.ifEmpty { campaigns?.firstOrNull()?.id.orEmpty() }
    fun leave(route: Route) { onClose(); done = null; nav.open(route) }
    BottomSheet(
        open, { done = null; onClose() }, "ชวนหลายคนพร้อมกัน",
        bottom = {
            val d = done
            when {
                d != null -> PillButton("ไปที่แคมเปญ", { leave(EmployerRoute.Campaign(d.campaign)) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                campaigns != null && campaigns.isEmpty() -> PillButton("สร้างแคมเปญ", { leave(EmployerRoute.CampaignNew()) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
                campaigns != null -> {
                    send.error?.takeIf { !it.needsPlan }?.let { CallError(it) }
                    PillButton(if (send.busy) "กำลังชวน" else if (picked.isEmpty()) "ชวน" else "ชวน ${picked.size} คน", {
                        send.run {
                            val n = Api.post<InvitedAnswer>("/v1/employer/campaigns/$to/invite", json("creatorIds" to picked)).invited.toInt()
                            done = InviteDone(to, n, picked.size - n)
                            Changes.tell("campaigns")
                        }
                    }, Modifier.fillMaxWidth(), size = ButtonSize.Large, enabled = picked.isNotEmpty(), busy = send.busy)
                }
            }
        },
    ) {
        val d = done
        when {
            d != null -> Text((if (d.invited > 0) "ชวนแล้ว ${d.invited} คน" else "ไม่มีใครถูกชวนเพิ่ม") + if (d.missed > 0) " อีก ${d.missed} คนอยู่ในแคมเปญแล้วหรือปิดโปรไฟล์ไป" else "")
            list != null -> Loaded(list, skeleton = { SkeletonRows(2) }) {
                if (campaigns.isNullOrEmpty()) Text("สร้างแคมเปญก่อน แล้วชวนคนในรายชื่อนี้ได้เลย รายชื่อยังอยู่ตอนกลับมา", color = Palette.Ink2)
                else Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Labelled("คนที่จะชวน") { ChipFlow(creators.map { it.id to it.name }, { it in picked }, { picked = if (it in picked) picked - it else picked + it }) }
                    PickField("แคมเปญ", campaigns.map { it.id to it.title }, to, { target = it })
                }
            }
        }
    }
    PlanLimit(send.error) { send.error = null; onClose() }
}
