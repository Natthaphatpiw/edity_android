package com.edity.app.editor.draw

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import androidx.core.graphics.createBitmap
import com.edity.app.core.generated.MediaAsset
import com.edity.app.editor.engine.Ink

/** The quiet card in an empty slot of a template: its number, what to film and how. Drawn from what the slot says when its picture did not come along */
internal object SlotCard {
    fun draw(a: MediaAsset): Bitmap? {
        val slot = a.slot ?: return null
        val w = (a.width ?: 540.0).toInt().coerceIn(200, 1080)
        val h = (a.height ?: 960.0).toInt().coerceIn(200, 1920)
        val i = slot.index.toInt()
        val b = createBitmap(w, h)
        val g = Canvas(b)
        val ink = Ink.of("#16191d")!!
        g.drawColor(Ink.of(if (i % 2 == 1) "#eef7d6" else "#e6f5ff")!!.argb)
        g.drawRect(22f, 22f, w - 22f, h - 22f, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f; color = ink.faded(0.28).argb; pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f) })
        fun write(text: String, weight: Int, px: Double, colour: Ink, y: Double, step: Double = 0.0, rows: Int = 1): Double {
            val p = VideoFonts.paint("noto-sans-thai", weight, px).apply { color = colour.argb }
            val out = ArrayList<String>()
            var line = ""
            for (word in VideoFonts.words(text)) if (line.isNotEmpty() && p.measureText(line + word) > w - 100) { out += line; line = word } else line += word
            var at = y
            for (row in (out + line).take(rows)) { g.drawText(row, 50f, at.toFloat(), p); at += step }
            return at
        }
        write("${i + 1}", 700, w * 0.3, ink, h * 0.36)
        write("ช่องที่ ${i + 1}", 500, w * 0.045, ink.faded(0.55), h * 0.42)
        val y = write(slot.label, 600, w * 0.075, ink, h * 0.52, w * 0.095, 4)
        write(slot.hint, 400, w * 0.05, ink.faded(0.7), y + w * 0.02, w * 0.07, 4)
        write("แทนที่ด้วยคลิปของคุณในหน้าตัดต่อ", 500, w * 0.042, ink.faded(0.5), h - 56.0)
        return b
    }
}
