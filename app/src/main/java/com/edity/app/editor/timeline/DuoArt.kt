package com.edity.app.editor.timeline

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.edity.app.design.DuoIcon
import com.edity.app.design.DuoRole
import com.edity.app.design.Palette

/** The app's icons painted inside another drawing: the timeline is one canvas */
internal class DuoArt {
    private val paths = HashMap<DuoIcon, List<Path>>()

    fun DrawScope.draw(icon: DuoIcon, center: Offset, size: Float, onInk: Boolean) {
        val list = paths.getOrPut(icon) { icon.layers.map { PathParser().parsePathString(it.d).toPath() } }
        fun tone(r: DuoRole): Color = when (r) {
            DuoRole.Main -> if (onInk) Color.White else Palette.Ink
            DuoRole.Soft -> if (onInk) Palette.DuoSoftOnInk else Palette.DuoSoft
            DuoRole.Cut -> if (onInk) Palette.Ink else Color.White
        }
        withTransform({ translate(center.x - size / 2, center.y - size / 2); scale(size / 32, size / 32, Offset.Zero) }) {
            icon.layers.forEachIndexed { i, l ->
                l.fill?.let { drawPath(list[i], tone(it), style = Fill) }
                l.stroke?.let { drawPath(list[i], tone(it), style = Stroke(l.width, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
            }
        }
    }
}
