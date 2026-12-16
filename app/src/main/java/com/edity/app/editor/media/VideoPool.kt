package com.edity.app.editor.media

import com.edity.app.core.generated.Clip
import com.edity.app.core.generated.MediaAsset
import com.edity.app.core.generated.Project
import com.edity.app.editor.draw.FrameSources
import com.edity.app.editor.draw.GlKit
import com.edity.app.editor.draw.PictureSource
import kotlin.math.abs

/**
 * The open videos of one drawing context. A clip keeps its stream; a clip that goes on where the one before it stopped takes that one over,
 * so a split costs nothing. Phones give out only a few decoders: not more than [most] are open, the longest unused closes first.
 */
internal class VideoPool(private val kit: GlKit, private val most: Int) {
    private val streams = ArrayList<VideoStream>()
    private val broken = HashMap<String, Long>()
    private var frame = 0L
    private var active = emptySet<String>()

    /** a new frame begins; [now] are the clips it shows, whose streams nobody may take */
    fun next(now: Set<String>) { frame++; active = now }

    /** null when the file is missing or the phone cannot read it */
    fun stream(c: Clip, a: MediaAsset, seconds: Double, spare: Boolean = false): VideoStream? {
        streams.firstOrNull { it.owner == c.id && it.asset == a.id }?.let { return use(it, c) }
        val want = (seconds * 1e6).toLong()
        streams.filter { it.asset == a.id && it.owner !in active && it.usedAt < frame }.minByOrNull { abs(it.shown - want) }?.let {
            if (!spare || streams.size >= most) return use(it, c)
        }
        val file = MediaShelf.file(a.id) ?: return null
        if (broken[a.id]?.let { System.currentTimeMillis() - it < 5000 } == true) return null
        while (streams.size >= most) if (!closeOne()) break
        while (true) {
            try {
                return use(VideoStream(kit, a.id, file).also { streams += it }, c)
            } catch (_: Exception) { // no decoder free, or a file this phone cannot read
                if (!closeOne()) { broken[a.id] = System.currentTimeMillis(); return null }
            }
        }
    }

    fun has(c: Clip) = streams.any { it.owner == c.id }
    /** is there a stream that stands just before [seconds] of this file and is free for it */
    fun goesOn(a: MediaAsset, seconds: Double) = streams.any { it.asset == a.id && it.shown != VideoStream.NONE && seconds * 1e6 - it.shown in -60_000.0..900_000.0 }

    private fun use(s: VideoStream, c: Clip): VideoStream {
        s.owner = c.id
        s.usedAt = frame
        return s
    }

    private fun closeOne(): Boolean {
        val s = streams.filter { it.owner !in active && it.usedAt < frame }.minByOrNull { it.usedAt } ?: return false
        close(s)
        return true
    }

    /** clips that are gone or changed their file let go of their streams */
    fun keep(p: Project) {
        streams.filter { s -> p.clips.none { it.id == s.owner && it.assetId == s.asset } }.forEach { it.owner = null }
    }

    fun close(s: VideoStream) {
        streams -= s
        s.release()
    }

    fun empty() {
        streams.forEach { it.release() }
        streams.clear()
        broken.clear()
    }
}

/** For the export and covers: waits for the exact frame */
internal class ExactSources(kit: GlKit) : FrameSources {
    private val pool = VideoPool(kit, 3)
    private val stills = Stills(wait = true)

    fun next(active: Set<String>) = pool.next(active)

    override fun video(clip: Clip, asset: MediaAsset, seconds: Double): PictureSource? {
        val s = pool.stream(clip, asset, seconds) ?: return null
        return try {
            s.to(seconds)
            s.sheet?.let { PictureSource(it, s.width, s.height, s.turn, listOf(asset.id, s.shown)) }
        } catch (_: IllegalStateException) { // the decoder died: a new one next frame
            pool.close(s)
            null
        }
    }

    override fun image(asset: MediaAsset) = stills.get(asset)

    fun release() {
        pool.empty()
        stills.release()
    }
}
