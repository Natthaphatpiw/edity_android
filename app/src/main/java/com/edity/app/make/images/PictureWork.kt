package com.edity.app.make.images

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import com.edity.app.core.media.jpeg
import com.edity.app.core.media.within
import com.edity.app.core.net.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File

/** pictures in and out of the AI; the sizes and the white edge are the website's (`lib/ai/images.ts`) */
internal object PictureWork {
    class Ready(val data: ByteArray, val ext: String, val width: Int, val height: Int)

    /** at most [side] px; with [cutout] the white around it is cut away, for an AI that could only draw on white */
    suspend fun prepare(raw: ByteArray, cutout: Boolean, side: Int = 1400): Ready? = withContext(Dispatchers.Default) {
        var art = decode(raw, side) ?: return@withContext null
        if (cutout) art = cutWhite(art)
        val clear = art.hasAlpha()
        val data = if (clear) ByteArrayOutputStream().also { art.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray() else art.jpeg(90)
        Ready(data, if (clear) "png" else "jpg", art.width, art.height)
    }

    /** a picture to be changed, as the server takes it: at most 1280 px and 4,000,000 characters */
    suspend fun source(file: File): JsonObject? {
        val raw = withContext(Dispatchers.IO) { runCatching { file.readBytes() }.getOrNull() } ?: return null
        val ready = prepare(raw, cutout = false, side = 1280) ?: return null
        val heavy = ready.data.size > 2_900_000
        val data = if (heavy) decode(ready.data, 1280)?.jpeg(85) ?: return null else ready.data
        return json("data" to Base64.encodeToString(data, Base64.NO_WRAP), "mimeType" to if (ready.ext == "png" && !heavy) "image/png" else "image/jpeg")
    }

    private fun decode(raw: ByteArray, side: Int): Bitmap? {
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, size)
        if (size.outWidth <= 0) return null
        var step = 1
        while (maxOf(size.outWidth, size.outHeight) / (step * 2) >= side) step *= 2
        val art = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = step }) ?: return null
        val turn = when (runCatching { ExifInterface(ByteArrayInputStream(raw)).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1)) { 3 -> 180f; 6 -> 90f; 8 -> 270f; else -> 0f }
        val up = if (turn == 0f) art else Bitmap.createBitmap(art, 0, 0, art.width, art.height, Matrix().apply { postRotate(turn) }, true)
        return up.within(side)
    }

    /** near-white points joined to the border become clear */
    private fun cutWhite(art: Bitmap): Bitmap {
        val w = art.width
        val h = art.height
        val px = IntArray(w * h)
        art.copy(Bitmap.Config.ARGB_8888, false).getPixels(px, 0, w, 0, 0, w, h)
        val seen = BooleanArray(w * h)
        // a point comes onto the stack once at most
        val stack = IntArray(w * h)
        var n = 0
        fun look(at: Int) {
            val c = px[at]
            if (seen[at] || (c shr 16 and 255) <= 236 || (c shr 8 and 255) <= 236 || (c and 255) <= 236) return
            seen[at] = true
            stack[n++] = at
        }
        for (x in 0 until w) { look(x); look((h - 1) * w + x) }
        for (y in 0 until h) { look(y * w); look(y * w + w - 1) }
        while (n > 0) {
            val at = stack[--n]
            px[at] = 0
            val x = at % w
            if (x > 0) look(at - 1)
            if (x < w - 1) look(at + 1)
            if (at >= w) look(at - w)
            if (at < (h - 1) * w) look(at + w)
        }
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }
}
