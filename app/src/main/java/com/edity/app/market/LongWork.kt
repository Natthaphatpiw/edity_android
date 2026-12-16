package com.edity.app.market

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.error
import androidx.compose.ui.unit.dp
import com.edity.app.core.net.ApiException
import com.edity.app.design.LinkButton
import com.edity.app.design.Palette
import com.edity.app.design.ProgressBar
import com.edity.app.design.Text
import com.edity.app.design.Type
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Work with a clip that takes a while: what it is doing, how far it is, a way to stop it */
@Stable
internal class LongWork(private val scope: CoroutineScope) {
    var doing by mutableStateOf("")
        private set
    var part by mutableFloatStateOf(0f)
        private set
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<ApiException?>(null)
    private var job: Job? = null

    fun say(what: String) { doing = what }

    fun run(what: String, block: suspend (step: (Float) -> Unit) -> Unit) {
        if (busy) return
        busy = true
        error = null
        part = 0f
        doing = what
        job = scope.launch {
            try {
                block { part = it }
            } catch (e: ApiException) {
                error = e
            } finally {
                busy = false
            }
        }
    }

    fun stop() { job?.cancel() }
}

@Composable
internal fun WorkProgress(work: LongWork, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(work.doing, style = Type.Sm, color = Palette.Ink2)
        ProgressBar(work.part, label = work.doing)
        LinkButton("ยกเลิก", work::stop, Modifier.align(Alignment.CenterHorizontally))
    }
}
