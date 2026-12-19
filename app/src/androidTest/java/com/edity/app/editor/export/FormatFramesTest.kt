package com.edity.app.editor.export

import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.util.Base64
import androidx.test.platform.app.InstrumentationRegistry
import com.edity.app.core.generated.ClipTransition
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.core.generated.TimelineTrack
import com.edity.app.core.media.frameShown
import com.edity.app.editor.ExportOptions
import com.edity.app.editor.engine.ProjectJson
import com.edity.app.editor.engine.TimelineOps
import com.edity.app.editor.engine.length
import com.edity.app.editor.engine.main
import com.edity.app.editor.media.MediaShelf
import com.edity.app.editor.media.PcmFile
import com.edity.app.editor.media.PcmFiles
import com.edity.app.editor.media.SoundMix
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * The project format of 2026-12-19 as the phone draws and hears it: one mixed frame of a transition against the numbers of
 * docs/EDITOR_FORMAT.md 2.6, footage that goes on past its out-point, and sound taken out of a video (4.3).
 */
class FormatFramesTest {
    private val runner = InstrumentationRegistry.getInstrumentation()
    private val red = intArrayOf(255, 0, 0)
    private val blue = intArrayOf(0, 0, 255)

    private fun colour(id: String, r: Int, g: Int, b: Int): MediaAsset {
        val picture = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(r, g, b)) }
        val png = ByteArrayOutputStream().also { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        return MediaAsset(id = id, kind = "image", name = id, url = "data:image/png;base64," + Base64.encodeToString(png, Base64.NO_WRAP), width = 8.0, height = 8.0)
    }

    /** red for a second, then blue coming in through [type] over 0.8 s */
    private fun redThenBlue(type: String): Project {
        val base = TimelineOps.create()
        val r = colour("ast_red", 255, 0, 0)
        val b = colour("ast_blue", 0, 0, 255)
        val a = TimelineOps.imageClip(r, 0.0, 1.0).copy(trackId = base.main.id)
        val into = TimelineOps.imageClip(b, 1.0, 2.0).copy(trackId = base.main.id, transition = ClipTransition(type, 0.8))
        return base.copy(assets = listOf(r, b), clips = listOf(a, into))
    }

    /** the frame as the player and the export draw it: red, green, blue of the px at (x, y) from the top left */
    private fun frame(p: Project, t: Double): (Int, Int) -> IntArray = runBlocking {
        val shot = requireNotNull(VideoExport.drawing { it.shot(p, t, 108, 192) })
        return@runBlocking { x: Int, y: Int -> shot.getPixel(x, y).let { intArrayOf(Color.red(it), Color.green(it), Color.blue(it)) } }
    }

    private fun near(a: IntArray, b: IntArray, by: Int = 6) = a.indices.all { abs(a[it] - b[it]) <= by }
    private fun check(at: (Int, Int) -> IntArray, x: Int, y: Int, want: IntArray, by: Int = 6) = at(x, y).let { assertTrue("($x, $y) is ${it.toList()}, not ${want.toList()}", near(it, want, by)) }

    @Test fun fadeMixesBothClips() {
        // p = 0.25: B over A at alpha in-out(0.25) = 0.0625
        check(frame(redThenBlue("fade"), 1.2), 54, 96, intArrayOf(239, 0, 16), 3)
        // p = 0.6: 0.744
        val late = frame(redThenBlue("fade"), 1.48)
        check(late, 54, 96, intArrayOf(65, 0, 190), 3)
        check(late, 3, 3, late(104, 188), 1)
    }

    @Test fun slideLeftPushesTheOldClipOut() {
        // p = 0.25: out = 0.578125, so B's left edge stands at (1 - out) * 108 = 45.56 and A fills what is left of it
        val at = frame(redThenBlue("slide-left"), 1.2)
        for (y in listOf(4, 96, 188)) {
            check(at, 20, y, red)
            check(at, 43, y, red)
            check(at, 48, y, blue)
            check(at, 100, y, blue)
        }
    }

    @Test fun wipeRightOpensFromTheLeft() {
        // p = 0.6: B inside 0 ..< in-out(0.6) * 108 = 80.35, A beyond
        val at = frame(redThenBlue("wipe-right"), 1.48)
        for (y in listOf(4, 96, 188)) {
            check(at, 3, y, blue)
            check(at, 78, y, blue)
            check(at, 83, y, red)
            check(at, 104, y, red)
        }
    }

    @Test fun wipeDownOpensFromTheTop() {
        // p = 0.6: B inside 0 ..< 0.744 * 192 = 142.8 from the top, A below
        val at = frame(redThenBlue("wipe-down"), 1.48)
        for (x in listOf(4, 54, 104)) {
            check(at, x, 3, blue)
            check(at, x, 140, blue)
            check(at, x, 146, red)
            check(at, x, 188, red)
        }
    }

    @Test fun circleOpensFromTheMiddle() {
        // p = 0.6: radius 0.744 * hypot(54, 96) = 81.95 around (54, 96)
        val at = frame(redThenBlue("circle"), 1.48)
        check(at, 54, 96, blue)
        check(at, 54, 17, blue)
        check(at, 54, 11, red)
        check(at, 54, 181, red)
        check(at, 2, 2, red)
        check(at, 105, 189, red)
        // across the middle the frame is narrower than the circle
        check(at, 1, 96, blue)
        check(at, 106, 96, blue)
        // before the cut and after the transition nothing is mixed
        val before = frame(redThenBlue("circle"), 0.98)
        check(before, 54, 96, red)
        check(before, 2, 2, red)
        val after = frame(redThenBlue("circle"), 1.81)
        check(after, 54, 96, blue)
        check(after, 2, 2, blue)
    }

    @Test fun aTypeFromANewerEdityIsAStraightCut() {
        val at = frame(redThenBlue("page-curl"), 1.2)
        check(at, 54, 96, blue)
        check(at, 2, 2, blue)
    }

    // ---- footage past the out-point

    /** one second of red with 440 Hz, then one second of blue with 880 Hz */
    private fun film(): Pair<MediaAsset, File> {
        val asset = MediaAsset(id = "fixture_${UUID.randomUUID()}", kind = "video", name = "fixture", duration = 2.0, width = 180.0, height = 320.0, hasAudio = true)
        val file = MediaShelf.place(asset.id, "mp4")
        runner.context.assets.open("edity-cut-source.mp4").use { src -> file.outputStream().use { src.copyTo(it) } }
        return asset to file
    }

    private fun isRed(c: IntArray) = c[0] > 150 && c[2] < 90
    private fun isBlue(c: IntArray) = c[2] > 150 && c[0] < 90

    @Test fun theClipGoingOutPlaysOnPastItsEnd() {
        val (film, file) = film()
        try {
            val green = colour("ast_green", 0, 255, 0)
            val base = TimelineOps.create()
            // red footage until its out-point at 0.9 s of the file; the file turns blue at 1 s
            val a = TimelineOps.videoClip(film, 0.0, 0.5, 0.9).copy(trackId = base.main.id)
            val b = TimelineOps.imageClip(green, 0.4, 2.0).copy(trackId = base.main.id, transition = ClipTransition("slide-left", 0.4))
            val p = base.copy(assets = listOf(film, green), clips = listOf(a, b))
            // p = 0.125: A is left of 72 and its file is at 0.95 s, still red
            assertTrue(isRed(frame(p, 0.45)(10, 96)))
            // p = 0.5: A is left of 13.5 and its file is at 1.1 s: blue, not the red of its last frame inside the clip
            val on = frame(p, 0.6)
            assertTrue(on(6, 96).toList().toString(), isBlue(on(6, 96)))
            check(on, 60, 96, intArrayOf(0, 255, 0))
            // a file with no more footage holds its last frame instead of going black
            val ending = p.copy(clips = listOf(TimelineOps.videoClip(film, 0.0, 1.5, 1.9).copy(trackId = base.main.id), b))
            val held = frame(ending, 0.6)
            assertTrue(held(6, 96).toList().toString(), isBlue(held(6, 96)))
            assertEquals(2.4, ending.length, 1e-6)
        } finally { file.delete() }
    }

    @Test fun exportMixesTheCutAndKeepsItsLength() = runBlocking {
        val (film, file) = film()
        val out = File(runner.targetContext.cacheDir, "edity-format-cut.mp4")
        try {
            val base = TimelineOps.create()
            val first = TimelineOps.videoClip(film, 0.0, 0.2, 0.7).copy(trackId = base.main.id)
            val second = TimelineOps.videoClip(film, 0.5, 1.3, 1.8).copy(trackId = base.main.id, transition = ClipTransition("wipe-right", 0.4))
            val p = base.copy(assets = listOf(film), clips = listOf(first, second), fps = 30.0)
            VideoExport.run(p, ExportOptions(height = 180, fps = 30)) {}.let { it.copyTo(out, overwrite = true); it.delete() }
            val reader = MediaMetadataRetriever()
            try {
                reader.setDataSource(out.absolutePath)
                // two clips of half a second: the transition takes nothing away
                val ms = requireNotNull(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)).toLong()
                assertTrue("duration=$ms", abs(ms - 1000) <= 1000.0 / 30)
                fun at(frame: Int): (Double, Double) -> IntArray {
                    val picture = requireNotNull(reader.frameShown(frame * 1_000_000L / 30))
                    return { x, y -> picture.getPixel((picture.width * x).toInt(), (picture.height * y).toInt()).let { intArrayOf(Color.red(it), Color.green(it), Color.blue(it)) } }
                }
                // frame 21 is 0.7 s: p = 0.5, B inside the left half, A beyond with its footage at 0.9 s, still red
                val mixed = at(21)
                assertTrue(mixed(0.17, 0.5).toList().toString(), isBlue(mixed(0.17, 0.5)))
                assertTrue(mixed(0.83, 0.5).toList().toString(), isRed(mixed(0.83, 0.5)))
                // frame 12 is 0.4 s, before the cut: red everywhere. Frame 28 is after the transition: blue everywhere
                val before = at(12)
                assertTrue(isRed(before(0.17, 0.5)) && isRed(before(0.83, 0.5)))
                val after = at(28)
                assertTrue(isBlue(after(0.17, 0.5)) && isBlue(after(0.83, 0.5)))
            } finally { reader.release() }
        } finally { file.delete(); out.delete() }
    }

    // ---- sound

    /** how loud the mix is between two moments, 0…1 */
    private fun level(mix: SoundMix, from: Double, to: Double): Double {
        mix.await()
        val count = ((to - from) * PcmFile.RATE).toInt()
        val out = FloatArray(count * 2)
        mix.fill(out, (from * PcmFile.RATE).toInt(), count)
        return sqrt(out.sumOf { (it * it).toDouble() } / out.size)
    }

    @Test fun soundTakenOutOfAVideoPlaysAndCountsAsSpeech() {
        val (film, file) = film()
        try {
            val base = TimelineOps.create().let { it.copy(assets = listOf(film), tracks = it.tracks + TimelineTrack("trk_a", "audio", "เสียง") + TimelineTrack("trk_b", "audio", "เสียง 2")) }
            // an audio clip whose file is a video: it sounds
            val music = TimelineOps.audioClip(film, 0.0, "music").copy(trackId = "trk_a", duration = 2.0, duck = true)
            val alone = level(SoundMix(base.copy(clips = listOf(music))), 1.2, 1.6)
            assertTrue("level=$alone", alone > 0.01)
            // a voice clip speaks from 1 s on: the music gives way to 0.32 of its level, and is untouched well before
            val voice = TimelineOps.audioClip(film, 1.0, "voice").copy(trackId = "trk_b", duration = 1.0, volume = 0.0001, duck = true)
            val both = SoundMix(base.copy(clips = listOf(music, voice)))
            assertEquals(0.32, level(both, 1.2, 1.6) / alone, 0.01)
            assertEquals(1.0, level(both, 0.2, 0.6) / level(SoundMix(base.copy(clips = listOf(music))), 0.2, 0.6), 0.01)
            // without the role nothing is speech here, and the music stays up
            assertEquals(1.0, level(SoundMix(base.copy(clips = listOf(music, voice.copy(role = "sfx")))), 1.2, 1.6) / alone, 0.01)
            // a voice never gives way to itself, whatever its switch says
            val said = level(SoundMix(base.copy(clips = listOf(voice.copy(volume = 1.0)))), 1.2, 1.6)
            assertTrue("level=$said", said > 0.01)
            assertEquals(1.0, said / level(SoundMix(base.copy(clips = listOf(voice.copy(volume = 1.0, duck = false)))), 1.2, 1.6), 0.001)
        } finally { file.delete(); PcmFiles.forget(MediaShelf.current.key, film.id) }
    }

    @Test fun soundTakenOutOfAVideoIsExported() = runBlocking {
        val (film, file) = film()
        val heard = "heard_${UUID.randomUUID()}"
        val out = MediaShelf.place(heard, "mp4")
        try {
            val black = colour("ast_black", 0, 0, 0)
            val base = TimelineOps.create().let { it.copy(assets = listOf(film, black), tracks = it.tracks + TimelineTrack("trk_a", "audio", "เสียง")) }
            val picture = TimelineOps.imageClip(black, 0.0, 1.0).copy(trackId = base.main.id)
            val voice = TimelineOps.audioClip(film, 0.0, "voice").copy(trackId = "trk_a", duration = 1.0)
            VideoExport.run(base.copy(clips = listOf(picture, voice)), ExportOptions(height = 180, fps = 30)) {}.let { it.copyTo(out, overwrite = true); it.delete() }
            val sound = requireNotNull(PcmFiles.whole(heard))
            assertEquals(1.0, sound.frames.toDouble() / PcmFile.RATE, 0.1)
            assertTrue("peak=${sound.peaks.maxOfOrNull { it.toInt() and 0xff }}", (sound.peaks.maxOfOrNull { it.toInt() and 0xff } ?: 0) > 12)
        } finally { file.delete(); out.delete(); PcmFiles.forget(MediaShelf.current.key, film.id); PcmFiles.forget(MediaShelf.current.key, heard) }
    }

    // ---- a project from the website

    @Test fun aWebProjectIsShown() {
        val p = ProjectJson.read(runner.context.assets.open("web-project.json").bufferedReader().readText()).project
        // 0.48 s into the circle the middle is the clip coming in and the corners are still the one going out
        val at = frame(p, 1.48)
        check(at, 54, 96, blue)
        check(at, 2, 2, red)
        check(at, 105, 189, red)
    }
}
