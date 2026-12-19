package com.edity.app.editor.play

import android.opengl.EGLSurface
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.Process
import android.view.Choreographer
import android.view.Surface
import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.editor.draw.Affine
import com.edity.app.editor.draw.Box
import com.edity.app.editor.draw.Edge
import com.edity.app.editor.draw.FrameRenderer
import com.edity.app.editor.draw.FrameSources
import com.edity.app.editor.draw.GlContext
import com.edity.app.editor.draw.GlKit
import com.edity.app.editor.draw.LayerBox
import com.edity.app.editor.draw.Painter
import com.edity.app.editor.draw.PictureSource
import com.edity.app.editor.draw.Shape
import com.edity.app.editor.engine.frameOf
import com.edity.app.editor.engine.from
import com.edity.app.editor.engine.Cuts
import com.edity.app.editor.engine.isVideo
import com.edity.app.editor.engine.length
import com.edity.app.editor.engine.videosAt
import com.edity.app.editor.media.Stills
import com.edity.app.editor.media.VideoPool
import com.edity.app.editor.media.VideoStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The player: draws the project on a surface with the same [FrameRenderer] as the export, at the time the sound is at, or where the
 * playhead stands. Everything of the drawing lives on one thread; the calls here may come from the main one.
 */
internal class PreviewEngine {
    /** where the frame lies on the surface, px, and how round its corners are */
    data class Place(val x: Float, val y: Float, val w: Float, val h: Float, val corner: Float)

    private val thread = HandlerThread("preview", Process.THREAD_PRIORITY_DISPLAY).apply { start() }
    private val handler = Handler(thread.looper)
    private val main = Handler(Looper.getMainLooper())

    /** on the main thread: the film ran out */
    var onEnd: () -> Unit = {}
    /** on the main thread, after a frame: where its clips sit, in shares of the frame (sizes both in widths) */
    var onBoxes: (List<LayerBox>) -> Unit = {}
    /** on the main thread: true while the picture asked for is still being read */
    var onWaiting: (Boolean) -> Unit = {}

    @Volatile private var project: Project? = null
    @Volatile private var playhead = 0.0
    @Volatile private var coarse = false
    @Volatile private var place: Place? = null
    private val sound = SoundPlayer { main.post { onEnd() } }

    // the drawing thread's own
    private var gl: GlContext? = null
    private var kit: GlKit? = null
    private var renderer: FrameRenderer? = null
    private var pool: VideoPool? = null
    private var stills: Stills? = null
    private var window: EGLSurface? = null
    private var windowSize = 0 to 0
    private var queued = false
    private var settled = true
    private var late = 0
    private var lastBoxes = emptyList<LayerBox>()
    private var told = false

    val playing get() = sound.playing
    val now get() = if (sound.playing) sound.now else playhead

    fun load(p: Project) {
        project = p
        sound.load(p)
        ask()
    }

    /** [coarse] while a finger drags: the nearest picture at once, the exact one when it rests */
    fun seek(t: Double, coarse: Boolean = false) {
        playhead = t
        this.coarse = coarse
        if (sound.playing) sound.start(t)
        ask()
    }

    fun play(from: Double) {
        playhead = from
        coarse = false
        sound.start(from)
        ask()
    }

    /** plays the pictures without their sound, from the next start on */
    var quiet
        get() = sound.quiet
        set(on) { sound.quiet = on }

    fun pause() {
        if (sound.playing) playhead = sound.now
        sound.stop()
        ask()
    }

    fun show(p: Place) {
        if (p == place) return
        place = p
        ask()
    }

    fun attach(surface: Surface, w: Int, h: Int) = handler.post {
        dropWindow()
        runCatching {
            val g = gl ?: GlContext().also { c ->
                gl = c
                val k = GlKit().also { kit = it }
                renderer = FrameRenderer(k)
                pool = VideoPool(k, 4)
                stills = Stills(wait = false) { ask() }
            }
            window = g.window(surface)
            windowSize = w to h
        }
        draw()
    }

    fun resize(w: Int, h: Int) { handler.post { windowSize = w to h; draw() } }

    /** waits: the surface may go as soon as this returns */
    fun detach() {
        val done = java.util.concurrent.CountDownLatch(1)
        handler.post { dropWindow(); pool?.empty(); done.countDown() }
        done.await(800, java.util.concurrent.TimeUnit.MILLISECONDS)
    }

    private fun dropWindow() {
        window?.let { gl?.drop(it) }
        window = null
    }

    /** a file arrived or was replaced */
    fun filesChanged(ids: Collection<String>) { handler.post { ids.forEach { stills?.forget(it) }; project?.let { sound.load(it) }; draw() } }

    fun release() {
        sound.stop()
        handler.post {
            dropWindow()
            pool?.empty()
            stills?.release()
            renderer?.release()
            gl?.release()
            gl = null
            thread.quitSafely()
        }
    }

    private val tick = Choreographer.FrameCallback { queued = false; draw() }

    private fun ask() { handler.post { queue() } }

    private fun queue() {
        if (queued || window == null) return
        queued = true
        Choreographer.getInstance().postFrameCallback(tick)
    }

    private inner class Live(val deadline: Long) : FrameSources {
        override fun video(clip: Clip, asset: MediaAsset, seconds: Double): PictureSource? {
            val s = pool!!.stream(clip, asset, seconds) ?: return null
            val same = s.shown != VideoStream.NONE
            return try {
                if (!s.to(seconds, deadline, coarse || sound.playing)) settled = false
                // a stream that jumped still holds the picture from before: better than a black flash
                s.sheet?.takeIf { same || s.shown != VideoStream.NONE || coarse }?.let { PictureSource(it, s.width, s.height, s.turn, listOf(asset.id, s.shown)) }
            } catch (_: IllegalStateException) { // the decoder was taken away: a new one next frame
                pool!!.failed(s)
                settled = false
                null
            }
        }

        override fun image(asset: MediaAsset): PictureSource? = stills!!.get(asset)
    }

    private fun draw() {
        val g = gl ?: return
        val win = window ?: return
        val p = project ?: return
        val at = place ?: return
        val r = renderer ?: return
        val k = kit ?: return
        val playing = sound.playing
        val began = System.nanoTime()
        val end = p.length
        val t = (if (playing) sound.now else playhead).coerceIn(0.0, max(0.0, end - 0.001))
        val (w, h) = size(p.aspectRatio, at, playing)
        settled = true
        val active = p.videosAt(t)
        pool!!.next(active)
        stills!!.next()
        pool!!.keep(p)
        g.rest()
        val sheet = r.draw(p, t, w, h, Live(began + if (playing) 11_000_000 else 24_000_000))
        g.use(win)
        val (sw, sh) = windowSize
        val frame = Box(0.0, 0.0, w.toDouble(), h.toDouble())
        val m = Affine().move(at.x.toDouble(), at.y.toDouble()).scale(at.w / w.toDouble(), at.h / h.toDouble())
        Painter(k, 0, sw, sh, flip = true).clear().quad(GlKit.Pipe.Layer, frame, m, shape = Shape(Edge.Round(frame, at.corner * w / at.w.toDouble())), tex = sheet)
        g.swap(win)
        k.give(sheet)

        val boxes = r.boxes.map { LayerBox(it.id, it.x / w, it.y / h, it.w / w, it.h / w, it.rotation) }
        if (boxes != lastBoxes) { lastBoxes = boxes; main.post { onBoxes(boxes) } }
        if (playing) {
            prepare(p, t, began + 14_000_000)
            // a phone that cannot keep up gets a smaller picture, not a slower one
            late = if (System.nanoTime() - began > 26_000_000) min(late + 1, 40) else max(late - 1, 0)
        }
        if (told == settled && !playing) { told = !settled; val wait = told; main.post { onWaiting(wait) } }
        if (playing || !settled) queue()
    }

    /** the next videos are opened and stand ready before their clips begin */
    private fun prepare(p: Project, t: Double, deadline: Long) {
        if (System.nanoTime() > deadline) return
        val soon = p.clips.filter { it.isVideo && it.start > t && it.start < t + 1.4 }.minByOrNull { it.start } ?: return
        val a = p.assets.firstOrNull { it.id == soon.assetId } ?: return
        // a clip that comes in with a transition cannot take over the stream of the one before it: that one plays on underneath
        if (!pool!!.has(soon) && Cuts.span(soon) <= 0 && pool!!.goesOn(a, soon.from - (soon.start - t))) return
        runCatching { pool!!.stream(soon, a, soon.from, spare = true)?.to(soon.from, deadline) }
    }

    /** drawn as large as it is seen, in a few steps so that letters are not drawn anew at every pinch */
    private fun size(shape: String, at: Place, playing: Boolean): Pair<Int, Int> {
        val (fw, fh) = frameOf(shape)
        val seen = at.w / fw
        var step = STEPS.firstOrNull { it >= seen * 0.94 } ?: 1.0
        if (playing && late > 12) step = min(step, 0.5)
        return (fw * step / 2).roundToInt() * 2 to (fh * step / 2).roundToInt() * 2
    }

    private companion object { val STEPS = listOf(0.25, 1 / 3.0, 0.5, 2 / 3.0, 0.8, 1.0) }
}
