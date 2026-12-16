package com.edity.app.shared

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.edity.app.core.net.ApiException
import com.edity.app.design.BottomSheet
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.kept
import com.edity.app.hub.deals.message
import com.edity.app.hub.planner.open
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.HubRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.Route

/**
 * The server says a plan is needed (402 `plan`): its sentence, and the way to the plans. Give it what
 * [com.edity.app.core.state.Action.error] holds; any other error shows nothing here.
 * Where plans are not sold in the app only the sentence shows.
 */
@Composable
fun PlanWall(error: ApiException?, onClose: () -> Unit, plans: Route, button: String = "ดูแพ็กเกจ Pro") {
    val nav = LocalNav.current
    val wall = error?.takeIf { it.needsPlan }
    val shown = kept(wall)
    BottomSheet(
        wall != null, onClose, "ต้องใช้แพ็กเกจที่สูงขึ้น",
        bottom = {
            PillButton(button, { onClose(); nav.open(plans) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
            PillButton("ไว้ก่อน", onClose, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        },
    ) { Text(shown?.message.orEmpty(), color = Palette.Ink2) }
}

/** what went wrong with a call behind a button, above that button; a missing plan or empty credits bring their way out */
@Composable
fun CallError(error: ApiException?, modifier: Modifier = Modifier, plans: Route = HubRoute.HubPlan) {
    val nav = LocalNav.current
    if (error == null) return
    when {
        error.needsPlan -> Notice(error.message, modifier, NoticeTone.Warn, "ดูแพ็กเกจ") { nav.open(plans) }
        error.needsCredits -> Notice(error.message, modifier, NoticeTone.Warn, "ดูเครดิต") { nav.open(AccountRoute.Credits) }
        else -> Notice(error.message, modifier, NoticeTone.Bad)
    }
}
