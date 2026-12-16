package com.edity.app.editor.media

import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import androidx.exifinterface.media.ExifInterface
import com.edity.app.core.generated.MediaAsset
import java.io.File

/** What a file is: kind, seconds, size the way it is watched, whether it has sound. Null when the phone cannot read it */
internal object MediaMeasure {
    fun of(file: File, id: String, name: String, type: String): MediaAsset? = when {
        type.startsWith("image/") -> picture(file, id, name)
        else -> sounding(file, id, name) ?: picture(file, id, name)
    }

    private fun picture(file: File, id: String, name: String): MediaAsset? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, o)
        if (o.outWidth <= 0) return null
        val side = runCatching { ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }.getOrDefault(1) in 5..8
        return MediaAsset(id = id, kind = "image", name = name, width = (if (side) o.outHeight else o.outWidth).toDouble(), height = (if (side) o.outWidth else o.outHeight).toDouble(), source = "upload")
    }

    private fun sounding(file: File, id: String, name: String): MediaAsset? {
        val ex = MediaExtractor()
        try {
            ex.setDataSource(file.path)
            var video: MediaFormat? = null
            var sound: MediaFormat? = null
            for (i in 0 until ex.trackCount) {
                val f = ex.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") && video == null) video = f else if (mime.startsWith("audio/") && sound == null) sound = f
            }
            val long = listOfNotNull(video, sound).maxOfOrNull { if (it.containsKey(MediaFormat.KEY_DURATION)) it.getLong(MediaFormat.KEY_DURATION) else 0L } ?: return null
            var seconds = ((video?.takeIf { it.containsKey(MediaFormat.KEY_DURATION) }?.getLong(MediaFormat.KEY_DURATION) ?: long).takeIf { it > 0 } ?: long) / 1e6
            if (seconds <= 0) seconds = read(file, MediaMetadataRetriever.METADATA_KEY_DURATION) / 1000.0
            if (seconds <= 0) return null
            if (video == null) return MediaAsset(id = id, kind = "audio", name = name, duration = seconds, hasAudio = true, source = "upload")
            val turn = if (video.containsKey(MediaFormat.KEY_ROTATION)) video.getInteger(MediaFormat.KEY_ROTATION) else 0
            val w = video.getInteger(MediaFormat.KEY_WIDTH).toDouble()
            val h = video.getInteger(MediaFormat.KEY_HEIGHT).toDouble()
            val side = turn % 180 != 0
            return MediaAsset(id = id, kind = "video", name = name, duration = seconds, width = if (side) h else w, height = if (side) w else h, hasAudio = sound != null, source = "upload")
        } catch (_: java.io.IOException) {
            return null
        } catch (_: RuntimeException) { // a broken container
            return null
        } finally {
            ex.release()
        }
    }

    private fun read(file: File, key: Int): Long {
        val r = MediaMetadataRetriever()
        return try {
            r.setDataSource(file.path)
            r.extractMetadata(key)?.toLongOrNull() ?: 0
        } catch (_: RuntimeException) {
            0
        } finally {
            r.release()
        }
    }
}
