package com.edity.app.editor.export

import android.graphics.Color
import android.media.MediaMetadataRetriever
import androidx.test.platform.app.InstrumentationRegistry
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.media.frame
import com.edity.app.core.media.frameShown
import com.edity.app.core.net.ApiException
import com.edity.app.editor.ExportOptions
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.main
import com.edity.app.editor.media.MediaShelf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.util.UUID
import kotlin.math.abs

class VideoExportTest {
    @Test fun missingVideoCannotBeExportedAsBlackFrames() {
        val missing = MediaAsset(id = UUID.randomUUID().toString(), kind = "video", duration = 1.0,
            width = 180.0, height = 320.0, hasAudio = false)
        val base = TimelineOps.create()
        val clip = TimelineOps.videoClip(missing, 0.0).copy(trackId = base.main.id)
        val p = base.copy(assets = listOf(missing), clips = listOf(clip))
        assertThrows(ApiException::class.java) {
            runBlocking { VideoExport.run(p, ExportOptions(height = 180)) {} }
        }
    }

    // Test file is one second of red/440 Hz, then one of blue/880 Hz.
    @Test fun trimmedVideoAndSound() = runBlocking {
        val runner = InstrumentationRegistry.getInstrumentation()
        val asset = MediaAsset(id = "fixture_${UUID.randomUUID()}", kind = "video", duration = 2.0,
            width = 180.0, height = 320.0, hasAudio = true)
        val input = MediaShelf.place(asset.id, "mp4")
        try {
            runner.context.assets.open("edity-cut-source.mp4").use { src ->
                input.outputStream().use { dst -> src.copyTo(dst) }
            }
            val base = TimelineOps.create()
            val blue = TimelineOps.videoClip(asset, 0.0, 1.25, 1.75).copy(trackId = base.main.id)
            val red = TimelineOps.videoClip(asset, 0.5, 0.25, 0.75).copy(trackId = base.main.id)
            for (rate in listOf(24, 30, 60)) {
                val p = base.copy(assets = listOf(asset), clips = listOf(blue, red), fps = rate.toDouble())
                val created = VideoExport.run(p, ExportOptions(height = 180, fps = rate)) {}
                val file = File(runner.targetContext.cacheDir, "edity-test-$rate.mp4")
                created.copyTo(file, overwrite = true)
                created.delete()
                val reader = MediaMetadataRetriever()
                try {
                    reader.setDataSource(file.absolutePath)
                    assertEquals("yes", reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO))
                    val ms = requireNotNull(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)).toLong()
                    assertTrue("fps=$rate duration=$ms", abs(ms - 1000) <= 1000.0 / rate)
                    for (frame in listOf(0, rate / 2 - 1, rate / 2, rate - 1)) {
                        val picture = requireNotNull(reader.frameShown(frame * 1_000_000L / rate))
                        val pixel = picture.getPixel(picture.width / 2, picture.height / 2)
                        picture.recycle()
                        val difference = Color.red(pixel) - Color.blue(pixel)
                        assertTrue("fps=$rate frame=$frame difference=$difference",
                            if (frame < rate / 2) difference < -100 else difference > 100)
                    }
                } finally { reader.release() }
            }
        } finally { input.delete() }
    }

    /** Android 8 gives nothing for the last frames of a file. A frozen frame or a filmstrip there must still be the end of the clip, not its start */
    @Test fun lastFramesOfAFileCanBeRead() {
        val runner = InstrumentationRegistry.getInstrumentation()
        val file = File(runner.targetContext.cacheDir, "last-frames.mp4")
        runner.context.assets.open("edity-cut-source.mp4").use { src -> file.outputStream().use { dst -> src.copyTo(dst) } }
        val reader = MediaMetadataRetriever()
        try {
            reader.setDataSource(file.absolutePath)
            for (back in 0..6) for (size in listOf(null, 99 to 176)) {
                val us = 2_000_000L - back * 16_667L
                val plain = reader.frame(us, MediaMetadataRetriever.OPTION_CLOSEST, size) != null
                val picture = reader.frameShown(us, size)
                assertNotNull("us=$us size=$size plain=$plain", picture)
                val pixel = picture!!.getPixel(picture.width / 2, picture.height / 2)
                if (size != null) assertEquals(size, picture.width to picture.height)
                picture.recycle()
                // the second half of the file is blue; its start is red
                assertTrue("us=$us size=$size plain=$plain", Color.blue(pixel) - Color.red(pixel) > 100)
                android.util.Log.i("EdityFrames", "us=$us size=$size plain=$plain")
            }
        } finally { reader.release(); file.delete() }
    }
}
