package com.edity.app.make

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.edity.app.design.Motion
import com.edity.app.design.Sky
import com.edity.app.design.SkyBackground
import com.edity.app.design.kept
import com.edity.app.make.cut.Cut
import com.edity.app.make.studio.CutAsking
import com.edity.app.make.studio.CutExpired
import com.edity.app.make.studio.CutFailed
import com.edity.app.make.studio.CutNeedsAccount
import com.edity.app.make.studio.CutNeedsCredits
import com.edity.app.make.studio.CutResult
import com.edity.app.make.studio.CuttingView
import com.edity.app.nav.LocalNav

/** The clip being made, over the desk: the wait, the questions, what stopped it, and the finished clip. Leaving it stops nothing */
@Composable
fun StudioCutScreen() {
    val nav = LocalNav.current
    val phase = Cut.phase
    // cancelled, or the app was closed in the meantime: the desk is the place to go on
    LaunchedEffect(phase == Cut.Phase.Idle) { if (phase == Cut.Phase.Idle) nav.back() }
    val scene = when (phase) {
        Cut.Phase.Working, Cut.Phase.Rendering, Cut.Phase.Done -> if (Cut.file != null) "result" else "working"
        is Cut.Phase.Failed -> "failed"
        else -> phase.toString()
    }
    Crossfade(scene, animationSpec = Motion.normal()) {
        when (it) {
            "working" -> CuttingView()
            "result" -> CutResult()
            "failed" -> CutFailed((phase as? Cut.Phase.Failed)?.why.orEmpty())
            Cut.Phase.Asking.toString() -> kept(Cut.questions)?.let { q -> CutAsking(q) }
            Cut.Phase.SignIn.toString() -> CutNeedsAccount()
            Cut.Phase.Credits.toString() -> CutNeedsCredits()
            Cut.Phase.Expired.toString() -> CutExpired()
            else -> SkyBackground(Sky.Tall) { }
        }
    }
}
