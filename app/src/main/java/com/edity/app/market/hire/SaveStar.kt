package com.edity.app.market.hire

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.edity.app.core.generated.CreatorCard
import com.edity.app.core.net.Api
import com.edity.app.core.net.ApiException
import com.edity.app.core.session.Session
import com.edity.app.core.state.Changes
import com.edity.app.design.Corner
import com.edity.app.design.Palette
import com.edity.app.design.Toasts
import com.edity.app.design.press
import com.edity.app.design.raised
import com.edity.app.nav.LocalNav
import com.edity.app.shared.RatingStar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Creators kept for later. The same person can be on screen twice, so what was just pressed is remembered here and
 * every star for that person follows it.
 */
object SavedCreators {
    private val changed = mutableStateMapOf<String, Boolean>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private fun key(id: String) = "${Session.user?.id.orEmpty()}:$id"

    fun has(c: CreatorCard) = changed[key(c.id)] ?: c.saved ?: false

    /** changes at once and goes back if the server says no */
    fun toggle(c: CreatorCard) {
        val next = !has(c)
        val k = key(c.id)
        changed[k] = next
        scope.launch {
            try {
                if (next) Api.put<Unit>("/v1/employer/saved/${c.id}") else Api.delete<Unit>("/v1/employer/saved/${c.id}")
                Changes.tell("saved")
            } catch (e: ApiException) {
                changed[k] = !next
                Toasts.show("${if (next) "เก็บ" else "เอาออก"}ไม่สำเร็จ ${e.message}")
            }
        }
    }
}

/** keeps a creator for later. [raised]: on its own round button, as in a page's bar */
@Composable
fun SaveStar(creator: CreatorCard, modifier: Modifier = Modifier, raised: Boolean = false) {
    val nav = LocalNav.current
    val on = SavedCreators.has(creator)
    Box(
        modifier.then(if (raised) Modifier.raised(Corner.pill) else Modifier).size(48.dp)
            .press(Corner.pill, label = if (on) "เอาออกจากที่เก็บไว้" else "เก็บไว้ก่อน") { nav.withAccount("เก็บครีเอเตอร์ไว้ดูทีหลัง") { SavedCreators.toggle(creator) } }
            .semantics { contentDescription = if (on) "เอา ${creator.name} ออกจากที่เก็บไว้" else "เก็บ ${creator.name} ไว้ก่อน"; selected = on },
        contentAlignment = Alignment.Center,
    ) { if (on) RatingStar(size = 26.dp) else StarOutline() }
}

/** an empty star that can be seen on white, unlike the pale one of a rating */
@Composable
private fun StarOutline() = Canvas(Modifier.size(22.dp)) {
    val r = size.width / 2
    val star = Path().apply {
        repeat(10) { i ->
            val a = -PI / 2 + i * PI / 5
            val d = if (i % 2 == 0) r else r * 0.5f
            val x = r + d * cos(a).toFloat()
            val y = r * 1.06f + d * sin(a).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(star, Palette.Ink, style = Stroke(1.8.dp.toPx(), join = StrokeJoin.Round))
}
