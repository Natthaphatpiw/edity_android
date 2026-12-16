package com.edity.app.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.ReferralSummary
import com.edity.app.core.media.shareText
import com.edity.app.core.net.Api
import com.edity.app.core.state.resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.CardHead
import com.edity.app.design.EdityCard
import com.edity.app.design.Glyph
import com.edity.app.design.Loaded
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.SkeletonRows
import com.edity.app.design.Text
import com.edity.app.design.Type

/** the account's own invite link, and what it brought */
@Composable
fun InviteFriends() {
    val context = LocalContext.current
    val mine = resource("referrals") { Api.get<ReferralSummary>("/v1/referrals/me") }
    EdityCard {
        CardHead("ชวนเพื่อนมาใช้ Edity")
        Loaded(mine, Modifier.padding(top = 8.dp), skeleton = { SkeletonRows(2) }) { r ->
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("เพื่อนสมัครผ่านลิงก์นี้และยืนยันอีเมล คุณกับเพื่อนได้คนละ ${r.bonusCredits.toInt()} เครดิต รับได้สูงสุด ${r.maxReferrals.toInt()} คน", style = Type.Sm, color = Palette.Ink2)
                Text((if (r.rewardedCount > 0) "ชวนสำเร็จ ${r.rewardedCount.toInt()} คน ได้แล้ว ${r.totalCreditsEarned.toInt()} เครดิต" else "ยังไม่มีเพื่อนที่สมัครครบขั้นตอน") + if (r.pendingCount > 0) " รอยืนยันอีเมล ${r.pendingCount.toInt()} คน" else "", style = Type.Sm)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PillButton("ส่งลิงก์ชวนเพื่อน", { context.shareText(r.link) }, kind = ButtonKind.Line, glyph = Glyph.Share)
                    PillButton("คัดลอกลิงก์", { context.copyText(r.link) }, kind = ButtonKind.Line)
                }
            }
        }
    }
}
