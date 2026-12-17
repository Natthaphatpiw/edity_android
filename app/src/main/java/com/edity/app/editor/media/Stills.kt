package com.edity.app.editor.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import com.edity.app.core.generated.MediaAsset
import com.edity.app.editor.draw.Gl
import com.edity.app.editor.draw.Keep
import com.edity.app.editor.draw.PictureRoom
import com.edity.app.editor.draw.PictureSource
import com.edity.app.editor.draw.SlotCard
import com.edity.app.editor.engine.isCard
import java.io.ByteArrayInputStream
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/** Pictures as textures for one drawing context. With [wait] a picture is read at once; without, it comes a moment later and [ready] is called */
internal class Stills(private val wait: Boolean, private val ready: () -> Unit = {}) {
    private val held = Keep<PictureSource>(PictureRoom.here.stills) { it.sheet.release() }
    private val decoded = ConcurrentHashMap<String, Bitmap>()
    private val asked = ConcurrentHashMap.newKeySet<String>()

    /** a new frame begins */
    fun next() = held.next()

    fun get(a: MediaAsset): PictureSource? {
        held[a.id]?.let { return it }
        val b = decoded.remove(a.id) ?: if (wait) StillFile.read(a, longest) else {
            if (asked.add(a.id)) worker.execute { StillFile.read(a, longest)?.let { decoded[a.id] = it; ready() } }
            null
        } ?: return null
        asked.remove(a.id)
        return held.put(a.id, PictureSource(Gl.upload(b, levels = true), b.width, b.height, stamp = a.id), b.byteCount * 4 / 3).also { b.recycle() }
    }

    /** the file of an asset changed or came later */
    fun forget(id: String) { asked.remove(id) }
    fun release() = held.empty()

    private companion object {
        val longest get() = PictureRoom.here.longest
        val worker = Executors.newFixedThreadPool(2)
    }
}

/** A picture asset as a bitmap, the right way up, not longer than asked */
internal object StillFile {
    fun read(a: MediaAsset, longest: Int): Bitmap? = runCatching {
        val file = MediaShelf.file(a.id)
        if (file != null) decode(file, longest)
        else if (a.url.startsWith("data:")) Base64.decode(a.url.substringAfter(','), Base64.DEFAULT).let { decode(it, longest) }
        else if (a.isCard) SlotCard.draw(a) else null
    }.getOrNull()

    private fun options(w: Int, h: Int, longest: Int) = BitmapFactory.Options().apply {
        inSampleSize = 1
        while (maxOf(w, h) / inSampleSize > longest) inSampleSize *= 2
        // a hair over the limit is better than half of it
        if (inSampleSize > 1 && maxOf(w, h) / (inSampleSize / 2) <= longest * 1.3) inSampleSize /= 2
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }

    fun decode(file: File, longest: Int): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, o)
        if (o.outWidth <= 0) return null
        return upright(BitmapFactory.decodeFile(file.path, options(o.outWidth, o.outHeight, longest)), runCatching { ExifInterface(file.path) }.getOrNull())
    }

    private fun decode(bytes: ByteArray, longest: Int): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        if (o.outWidth <= 0) return null
        return upright(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options(o.outWidth, o.outHeight, longest)), runCatching { ExifInterface(ByteArrayInputStream(bytes)) }.getOrNull())
    }

    private fun upright(b: Bitmap?, exif: ExifInterface?): Bitmap? {
        if (b == null) return null
        val m = Matrix()
        when (exif?.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            2 -> m.postScale(-1f, 1f)
            3 -> m.postRotate(180f)
            4 -> m.postScale(1f, -1f)
            5 -> { m.postRotate(90f); m.postScale(-1f, 1f) }
            6 -> m.postRotate(90f)
            7 -> { m.postRotate(270f); m.postScale(-1f, 1f) }
            8 -> m.postRotate(270f)
            else -> return b
        }
        return Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true).also { if (it !== b) b.recycle() }
    }
}
