package com.edity.app.make.templates

import android.graphics.Canvas
import android.graphics.Paint
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.util.Base64
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import com.edity.app.R
import com.edity.app.core.Core
import com.edity.app.core.generated.TemplateSpec
import com.edity.app.core.media.jpeg
import com.edity.app.design.Palette
import kotlin.math.roundToInt

/** the cover of a template nobody has filmed yet, as a data address: its name, its length, and the slots as wide as they are long (`drawCover` of the website) */
internal fun specCover(spec: TemplateSpec): String {
    val w = 540
    val h = if (spec.aspectRatio == "3:4") 720 else 960
    val art = createBitmap(w, h)
    val g = Canvas(art)
    val ink = Palette.Ink.toArgb()
    fun pen(font: Int, size: Float, color: Int = ink) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { typeface = ResourcesCompat.getFont(Core.context, font); textSize = size; this.color = color }
    g.drawColor(Palette.SkyTint.toArgb())
    val name = StaticLayout.Builder.obtain(spec.title, 0, spec.title.length, pen(R.font.notosansthai_bold, w * 0.1f), w - 96).setMaxLines(4).setEllipsize(TextUtils.TruncateAt.END).build()
    val top = h * 0.11f
    g.withSave {
        g.translate(48f, top)
        name.draw(g)
    }
    val total = spec.seconds.coerceAtLeast(1.0)
    g.drawText("${spec.slots.size} ช่อง ${spec.seconds.roundToInt()} วิ", 50f, top + name.height + w * 0.07f, pen(R.font.notosansthai_medium, w * 0.045f, Palette.Ink2.toArgb()))
    var x = 48f
    val fill = Paint()
    val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = Palette.Ink.copy(alpha = 0.75f).toArgb() }
    spec.slots.forEachIndexed { i, s ->
        val wide = (s.duration / total * (w - 96) - 6).toFloat().coerceAtLeast(14f)
        fill.color = (if (i % 2 == 1) Palette.TrackCaption else Palette.Card).toArgb()
        g.drawRect(x, h * 0.62f, x + wide, h * 0.82f, fill)
        g.drawRect(x, h * 0.62f, x + wide, h * 0.82f, line)
        if (wide > 26) g.drawText("${i + 1}", x + 8, h * 0.62f + w * 0.055f, pen(R.font.notosansthai_semibold, w * 0.04f))
        x += wide + 6
    }
    return "data:image/jpeg;base64," + Base64.encodeToString(art.jpeg(88), Base64.NO_WRAP)
}
