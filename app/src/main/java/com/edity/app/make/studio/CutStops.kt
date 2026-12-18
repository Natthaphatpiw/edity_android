package com.edity.app.make.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.edity.app.core.format.number
import com.edity.app.core.format.thDate
import com.edity.app.core.format.whole
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.resource
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.Ground
import com.edity.app.design.LocalGround
import com.edity.app.design.Notice
import com.edity.app.design.NoticeTone
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.Text
import com.edity.app.design.Toasts
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.editor.openEditor
import com.edity.app.make.cut.Ai
import com.edity.app.make.cut.Cut
import com.edity.app.make.cut.CutDesk
import com.edity.app.make.cut.HeldState
import com.edity.app.make.cut.credits
import com.edity.app.make.cut.quietly
import com.edity.app.make.cut.sellsHere
import com.edity.app.nav.AccountRoute
import com.edity.app.nav.LocalNav
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/** "edit it myself": the clips of the desk as a plain project, at no cost */
@Composable
private fun ByHand(text: String = "ตัดต่อเองใน Editor", main: Boolean = false) {
    val nav = LocalNav.current
    val scope = rememberCoroutineScope()
    PillButton(text, {
        val clips = Cut.order
        scope.launch {
            try {
                // the order on this page, also when the desk has been used for another clip since
                if (clips != null) CutDesk.change { clips }
                Cut.reset()
                CutDesk.byHand()?.let { nav.back(); nav.openEditor(it) }
            } catch (e: ApiException) {
                Toasts.show(e.message)
            }
        }
    }, Modifier.fillMaxWidth(), kind = if (main) ButtonKind.Ink else ButtonKind.Line, size = ButtonSize.Large)
}

/** back to the finished clip when there is one, else to the desk with the files still on it */
@Composable
private fun BackToClip() = PillButton(if (Cut.file == null) "กลับไปเลือกไฟล์" else "กลับไปที่คลิป", Cut::stepBack, Modifier.fillMaxWidth(), kind = ButtonKind.Quiet)

/** the AI works on an account; the clips wait here */
@Composable
internal fun CutNeedsAccount() = CutStage {
    val nav = LocalNav.current
    val files = Cut.order?.clips?.size ?: 0
    StageWords(
        "เข้าสู่ระบบก่อนให้ Edity ตัดคลิป",
        "งานที่ AI ทำใช้เครดิตของบัญชี สมัครใหม่ได้${Ai.bonus?.let { " $it " }.orEmpty()}เครดิตฟรี" +
            if (files > 0 && Cut.file == null) " คลิปที่เลือกไว้ $files ไฟล์ยังอยู่ครบ เข้าสู่ระบบแล้วเริ่มตัดต่อทันที" else "",
    )
    StageActions {
        PillButton("เข้าสู่ระบบหรือสมัครฟรี", { nav.withAccount("ให้ Edity ตัดคลิป") { Cut.again() } }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        if (Cut.file == null) ByHand()
        BackToClip()
    }
    Text("ตัดต่อเองและใช้เทมเพลตได้โดยไม่ต้องมีบัญชี", Modifier.fillMaxWidth().padding(top = 6.dp), style = Type.Sm, color = Palette.Ink2, align = TextAlign.Center)
}

@Serializable private class FreeLook(val available: Boolean = false, val nextAt: String? = null)

/** Out of credits, or the account is paused: what still works, and the free look at the first seconds */
@Composable
internal fun CutNeedsCredits() = CutStage {
    val nav = LocalNav.current
    val user = Session.user
    val waiting = Cut.file == null
    if (user?.status == "suspended") {
        StageWords("บัญชีนี้ถูกพักการใช้ AI", "ติดต่อทีม Edity เพื่อเปิดใช้อีกครั้ง ระหว่างนี้ตัดต่อเองและใช้เทมเพลตได้ตามปกติ")
        StageActions {
            if (waiting) ByHand(main = true)
            PillButton("ติดต่อทีม Edity", { nav.open(AccountRoute.Support) }, Modifier.fillMaxWidth(), kind = ButtonKind.Line, size = ButtonSize.Large)
            BackToClip()
        }
        return@CutStage
    }
    val have = (user?.credits ?: 0.0).coerceAtLeast(0.0)
    val free = resource("free-look") { Api.get<FreeLook>("/v1/ai/preview") }.data
    // topped up in the meantime: the clip goes on by itself
    var before by rememberSaveable { mutableDoubleStateOf(have) }
    LaunchedEffect(have) {
        if (have > before && Cut.phase == Cut.Phase.Credits) Cut.again()
        before = have
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { quietly { Session.refresh() } }
    val typical = Ai.typical?.clip?.takeIf { it > 0 }?.whole
    StageWords(
        "เครดิตไม่พอสำหรับคลิปนี้",
        (if (typical != null) "คลิปหนึ่งใช้ราว $typical เครดิต ตอนนี้มี ${number(have)} เครดิต" else "ตอนนี้มี ${number(have)} เครดิต") + if (waiting) " คลิปที่เลือกไว้ยังอยู่ครบ" else " งานที่ทำไว้ยังอยู่ครบ",
    )
    StageActions {
        if (sellsHere) PillButton(if (waiting) "เติมเครดิตแล้วตัดต่อเลย" else "เติมเครดิต", { nav.open(AccountRoute.Credits) }, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        if (waiting) ByHand("ตัดต่อเองใน Editor ไม่ใช้เครดิต", main = !sellsHere)
        if (waiting && free?.available == true) Column(Modifier.fillMaxWidth().background(Palette.NoteSky, Corner.inner).padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("ขอดูก่อนได้ 15 วินาทีแรก ไม่คิดเงิน", style = Type.Base.medium)
            Text("Edity ตัดช่วงต้นของคลิปให้ดู มีลายน้ำ ถ้าชอบค่อยเติมเครดิตแล้วตัดทั้งคลิป", style = Type.Sm)
            CompositionLocalProvider(LocalGround provides Ground.Desk) { PillButton("ดูตัวอย่างฟรี", { Cut.order?.let { Cut.start(it, preview = true) } }, Modifier.padding(top = 8.dp), kind = ButtonKind.Line) }
        }
        val next = free?.nextAt
        if (waiting && free?.available == false && next != null) Text("ใช้ตัวอย่างฟรีไปแล้ว ดูตัวอย่างฟรีได้อีกครั้งวันที่ ${thDate(next)}", style = Type.Sm, color = Palette.Ink2)
        Cut.refused?.let { Notice(it, tone = NoticeTone.Bad) }
        BackToClip()
    }
}

@Composable
internal fun CutFailed(why: String) = CutStage {
    StageWords(if (Cut.paused) HeldState.Offline.title else "ตัดคลิปไม่สำเร็จ", if (!Cut.keeping) null else if (Cut.paused) HeldState.Offline.line else HeldState.Failed.line)
    Notice(why, Modifier.padding(top = 10.dp), NoticeTone.Bad)
    StageActions {
        PillButton("ลองอีกครั้ง", Cut::again, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        if (Cut.file == null) ByHand()
        BackToClip()
    }
}

/** The server let go of what it had for this clip: going on costs credits again, so it is asked first */
@Composable
internal fun CutExpired() = CutStage {
    StageWords(HeldState.Expired.title, HeldState.Expired.line)
    StageActions {
        PillButton("ทำต่อด้วยเครดิตใหม่", Cut::startOver, Modifier.fillMaxWidth(), size = ButtonSize.Large)
        if (Cut.file == null) ByHand()
        BackToClip()
    }
}
