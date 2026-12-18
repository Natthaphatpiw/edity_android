package com.edity.app.make

import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.edity.app.core.Core
import com.edity.app.core.format.number
import com.edity.app.core.format.whole
import com.edity.app.core.media.pickMedia
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.retain
import com.edity.app.design.AskDialog
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Segmented
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.editor.media.ProjectShelf
import com.edity.app.editor.openEditor
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.Cut
import com.edity.app.make.cut.CutCost
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.CutOrder
import com.edity.app.make.cut.credits
import com.edity.app.make.cut.HeldCuts
import com.edity.app.make.cut.HeldState
import com.edity.app.make.cut.freeAi
import com.edity.app.make.studio.ClipsPart
import com.edity.app.make.studio.CutBanner
import com.edity.app.make.studio.CutButton
import com.edity.app.make.studio.CutSentence
import com.edity.app.make.studio.EditySays
import com.edity.app.make.studio.ExtrasPart
import com.edity.app.make.studio.HandedNote
import com.edity.app.make.studio.HeldBanner
import com.edity.app.make.studio.MemoryPart
import com.edity.app.make.studio.NotePart
import com.edity.app.make.studio.ReferencePart
import com.edity.app.make.studio.SheetPage
import com.edity.app.nav.EditorRoute
import com.edity.app.nav.LocalNav
import com.edity.app.nav.MakeRoute
import kotlinx.coroutines.launch

/** The middle tab: น้อง Edity asks what to cut. The answer is a sentence with words to press, the clips, and a note */
@Composable
fun StudioScreen(route: MakeRoute.Studio) {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val order = CutDesk.order
    var replacing by rememberSaveable { mutableStateOf(false) }
    var dropping by rememberSaveable { mutableStateOf(false) }
    val shelf = ProjectShelf.current.held
    /** the clip that waits for another try */
    val held = shelf.states[HeldCuts.STUDIO].takeIf { !Cut.open }
    val handed = retain("handed") { mutableStateOf(route == MakeRoute.Studio()) }
    val pickClips = pickMedia(PickVisualMedia.VideoOnly, CutOrder.CLIPS) { CutDesk.addClips(it) }
    val pickReference = pickMedia(PickVisualMedia.VideoOnly) { CutDesk.follow(it.first()) }

    LaunchedEffect(Unit) { if (!handed.value) { handed.value = true; CutDesk.take(route) } }
    LaunchedEffect(Session.user?.id) {
        launch { try { Ai.load() } catch (_: ApiException) { } }
        launch { try { CutDesk.loadMemory() } catch (_: ApiException) { } }
    }

    fun begin() {
        Cut.start(CutDesk.order)
        nav.open(MakeRoute.StudioCut)
    }
    fun byHand() {
        scope.launch {
            val id = try { CutDesk.byHand() } catch (e: ApiException) { Toasts.show(e.message); return@launch }
            if (id == null) nav.open(EditorRoute.Editor()) else nav.openEditor(id)
        }
    }
    fun go() {
        if (CutDesk.ready()) { if (Cut.busy || held != null && held != HeldState.Lost) replacing = true else begin(); return }
        if (CutDesk.nudge == CutOrder.Missing.Reference) pickReference() else pickClips()
    }

    SheetPage(
        state = scroll,
        head = { EditySays(greeting(order)) },
        bottom = {
            val coming = CutDesk.coming("clips") + CutDesk.coming("reference") > 0
            val text = when {
                coming -> "กำลังเตรียมคลิป"
                order.missing == CutOrder.Missing.Reference -> "เลือกคลิปต้นแบบ"
                order.missing == CutOrder.Missing.Clips -> "เลือกคลิปของคุณ"
                order.follows -> "ตัดตามคลิปต้นแบบ"
                else -> "ให้ Edity ตัดให้"
            }
            CutButton(text, CutCost(order).label, ::go, busy = coming)
        },
    ) {
        if (Cut.open) CutBanner { nav.open(MakeRoute.StudioCut) }
        else if (held != null) HeldBanner(held, onGo = { scope.launch { Cut.goOn(asked = true); if (Cut.open) nav.open(MakeRoute.StudioCut) } }, onDrop = { dropping = true })
        if (CutDesk.from.isNotEmpty()) HandedNote(CutDesk.from, CutDesk::dropNote)
        Segmented(listOf(false to "ให้ Edity คิดให้", true to "ตัดตามต้นแบบ"), order.follows, { CutDesk.change { copy(follows = it) } })
        CutSentence()
        if (order.follows) ReferencePart(pickReference)
        ClipsPart(pickClips)
        NotePart()
        ExtrasPart()
        MemoryPart()
        PillButton("ตัดต่อเองใน Editor", ::byHand, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
        CostLine(order)
    }

    AskDialog(
        replacing, { replacing = false }, if (Cut.busy) "มีอีกคลิปกำลังตัดอยู่" else "มีคลิปที่ AI ทำค้างไว้", if (Cut.busy) "หยุดแล้วเริ่มคลิปนี้" else "ลบแล้วเริ่มคลิปนี้", { replacing = false; begin() },
        text = if (Cut.busy) "หยุดคลิปนั้นแล้วเริ่มคลิปนี้ไหม" else "ลบคลิปนั้นแล้วเริ่มคลิปนี้ไหม", cancel = if (Cut.busy) "ไม่หยุด" else "เก็บไว้ก่อน",
    )
    AskDialog(
        dropping, { dropping = false }, "ลบคลิปที่ AI ทำค้างไว้ไหม", "ลบคลิปนี้", { dropping = false; Core.scope.launch { shelf.discard(HeldCuts.STUDIO) } },
        text = "ไฟล์ต้นฉบับในเครื่องยังอยู่ แต่ขั้นที่ AI ทำไว้แล้วเอากลับมาไม่ได้", cancel = "เก็บไว้",
    )
}

private fun greeting(order: CutOrder) = when {
    CutDesk.nudge == CutOrder.Missing.Reference -> "ใส่คลิปต้นแบบก่อน 1 คลิป"
    CutDesk.nudge == CutOrder.Missing.Clips -> "ใส่คลิปที่ต้องการตัดต่อก่อน"
    order.follows -> "อยากให้ตัดตามคลิปไหน ส่งมาได้เลย"
    else -> "วันนี้ตัดอะไรดี เติมคำให้หน่อย"
}

/** what this cut costs the account, or that it needs one */
@Composable
private fun CostLine(order: CutOrder) {
    val user = Session.user
    val off = CutCost(order).discount
    val text = when {
        user == null -> "ให้ AI ตัดต้องเข้าสู่ระบบก่อน${Ai.bonus?.let { " สมัครใหม่ได้ $it เครดิตฟรี" }.orEmpty()} กดตัดได้เลย คลิปที่เลือกไว้จะยังอยู่"
        Session.freeAi -> "บัญชีทดลองใช้: ให้ AI ตัดได้โดยไม่หักเครดิต"
        else -> "คุณมี ${number(user.credits)} เครดิต ขั้นตอนที่ไม่สำเร็จไม่คิดเครดิต" + if (order.tier == "pro" && off > 0) " ราคานี้ลดให้สมาชิก Pro ${off.whole}% แล้ว" else ""
    }
    Text(text, Modifier.fillMaxWidth(), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
}
