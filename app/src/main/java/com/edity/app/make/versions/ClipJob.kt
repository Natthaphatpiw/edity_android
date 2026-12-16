package com.edity.app.make.versions

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.edity.app.core.net.ApiException
import com.edity.app.design.ButtonKind
import com.edity.app.design.ButtonSize
import com.edity.app.design.Corner
import com.edity.app.design.NumberText
import com.edity.app.design.Palette
import com.edity.app.design.PillButton
import com.edity.app.design.ProgressBar
import com.edity.app.design.Text
import com.edity.app.design.Type
import com.edity.app.design.medium
import com.edity.app.design.raised
import com.edity.app.shared.CallError
import com.edity.app.shared.askBeforeLeaving
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** One long piece of work at a time (rendering, uploading): what is happening, how far, what went wrong, and a way to stop it */
@Stable
internal class ClipJob(private val scope: CoroutineScope) {
    var label by mutableStateOf<String?>(null)
        private set
    var part by mutableFloatStateOf(0f)
        private set
    var error by mutableStateOf<ApiException?>(null)
    private var job: Job? = null
    /** which run may still speak: an upload can report its last bit after the work is over, and that must not bring the bar back */
    private var turn = 0
    val busy get() = label != null

    /** [work] tells through `step(label, part)` where it is */
    fun run(label: String, work: suspend (step: (String, Float) -> Unit) -> Unit) {
        if (busy) return
        this.label = label
        part = 0f
        error = null
        val mine = ++turn
        job = scope.launch {
            val step = { l: String, p: Float -> if (turn == mine && busy) { this@ClipJob.label = l; part = p.coerceIn(0f, 1f) } }
            try { work(step) } catch (e: ApiException) { if (turn == mine) error = e } finally { if (turn == mine) this@ClipJob.label = null }
        }
    }

    fun cancel() {
        turn++
        job?.cancel()
        label = null
    }

    fun fail(text: String) { error = ApiException(400, text) }
}

/** the running work with its bar, or what went wrong with the way out of it */
@Composable
internal fun JobNote(job: ClipJob) {
    val label = job.label
    if (label == null) return CallError(job.error)
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    Column(Modifier.fillMaxWidth().raised(Corner.inner, Palette.Card).padding(start = 18.dp, end = 10.dp, top = 14.dp, bottom = 6.dp)) {
        Row(Modifier.padding(end = 8.dp, bottom = 8.dp)) {
            Text(label, Modifier.weight(1f), style = Type.Base.medium)
            NumberText("${(job.part * 100).toInt()}%", style = Type.Sm, color = Palette.Ink2)
        }
        ProgressBar(job.part, Modifier.padding(end = 8.dp), label = label)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("เปิดหน้านี้ค้างไว้จนเสร็จ", Modifier.weight(1f), style = Type.Sm, color = Palette.Ink2)
            PillButton("ยกเลิก", job::cancel, kind = ButtonKind.Quiet, size = ButtonSize.Small)
        }
    }
}

/** back asks first while work is running */
@Composable
internal fun askBeforeStopping(job: ClipJob) = askBeforeLeaving(job.busy, "งานนี้ยังไม่เสร็จ", "หยุดและปิด", "ทำต่อ")
