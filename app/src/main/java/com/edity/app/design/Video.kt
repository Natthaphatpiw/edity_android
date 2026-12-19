package com.edity.app.design

import android.animation.ValueAnimator
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.edity.app.core.Core
import com.edity.app.core.net.Http
import com.edity.app.core.net.await
import com.edity.app.core.Hosts
import com.edity.app.core.format.clock
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.IOException

/** A clip that plays: where it is, and how to steer it. Made with [rememberVideo], shown with [Video] */
@Stable
class VideoState internal constructor(private val url: String, start: Double) {
    var playing by mutableStateOf(false)
        private set
    /** where it is; moves while it plays */
    var seconds by mutableDoubleStateOf(start)
        private set
    /** 0 until the file has been opened */
    var length by mutableDoubleStateOf(0.0)
        private set
    var failed by mutableStateOf(false)
        private set
    /** the first picture is there, so the poster may go */
    internal var drawn by mutableStateOf(false)
        private set
    /** width / height, 0 until known */
    internal var ratio by mutableFloatStateOf(0f)
        private set

    /** it ran out of picture and waits for the line */
    private var short by mutableStateOf(false)

    /** asked to play, and there is nothing to show yet */
    val opening get() = playing && (length == 0.0 || short) && !failed

    private var look: Job? = null
    private var player: MediaPlayer? = null
    private var ready = false
    private var surface: Surface? = null
    internal var loop = false
        set(on) { field = on; player?.isLooping = on }
    internal var muted = false
        set(on) { field = on; player?.let(::volume) }

    fun toggle() = if (playing) pause() else play()

    fun play() {
        playing = true
        if (player == null) open()
        if (!ready) return
        if (length > 0 && seconds > length - 0.1) seek(0.0)
        player?.start()
    }

    fun pause() {
        playing = false
        if (ready) player?.pause()
    }

    fun seek(to: Double) {
        seconds = if (length > 0) to.coerceIn(0.0, length) else to.coerceAtLeast(0.0)
        if (ready) player?.seekTo((seconds * 1000).toLong(), MediaPlayer.SEEK_CLOSEST) else if (player == null) open()
    }

    /** the file is opened on the first play, so a page with ten clips costs nothing */
    private fun open() {
        failed = false
        player = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build())
            isLooping = loop
            volume(this)
            setSurface(surface)
            setOnVideoSizeChangedListener { _, w, h -> if (w > 0 && h > 0) ratio = w.toFloat() / h }
            setOnInfoListener { _, what, _ ->
                when (what) {
                    MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> { drawn = true; short = false }
                    MediaPlayer.MEDIA_INFO_BUFFERING_START -> short = true
                    MediaPlayer.MEDIA_INFO_BUFFERING_END -> short = false
                }
                false
            }
            setOnCompletionListener { playing = false; seconds = length }
            setOnErrorListener { _, _, _ -> fail(); true }
            setOnPreparedListener {
                ready = true
                length = it.duration.coerceAtLeast(0) / 1000.0
                // asked for without a play: its picture shows, the first one too
                if (seconds > 0 || !playing) it.seekTo((seconds * 1000).toLong(), MediaPlayer.SEEK_CLOSEST)
                if (playing) it.start()
            }
            runCatching { setDataSource(Core.context, Hosts.absolute(url).toUri()); prepareAsync() }.onFailure { fail() }
        }
        if (player != null) lookForFile()
    }

    /** The system's player tries a missing file again for half a minute before it says so. This asks for the first byte beside it */
    private fun lookForFile() {
        val address = Hosts.absolute(url)
        if (!address.startsWith("http")) return
        look = Core.scope.launch {
            val gone = try { Http.client.newCall(Request.Builder().url(address).header("Range", "bytes=0-0").build()).await { it.code in 400..499 && it.code != 416 } } catch (_: IOException) { false }
            if (gone && !ready) fail()
        }
    }

    private fun volume(p: MediaPlayer) = if (muted) p.setVolume(0f, 0f) else p.setVolume(1f, 1f)

    private fun fail() {
        close()
        failed = true
    }

    internal fun tick() { if (ready && playing) player?.let { seconds = it.currentPosition / 1000.0 } }

    internal fun show(on: Surface?) {
        surface = on
        player?.setSurface(on)
    }

    internal fun close() {
        look?.cancel()
        look = null
        player?.release()
        player = null
        ready = false
        playing = false
        drawn = false
        short = false
    }
}

/** keeps its place through rotation */
@Composable
fun rememberVideo(url: String): VideoState = rememberSaveable(url, saver = Saver({ it.seconds }, { VideoState(url, it) })) { VideoState(url, 0.0) }

/** starts by itself, unless the phone is set to remove animations: then the clip waits for a tap. [still]: it has no poster, so its first picture is shown while it waits */
fun VideoState.playUnasked(still: Boolean = false) { if (ValueAnimator.areAnimatorsEnabled()) play() else if (still) seek(seconds) }

/**
 * A clip from the server or this phone. A tap plays and pauses; it stops when the app goes to the back.
 * Give it a size through [modifier]. [crop] fills that size, else the whole picture shows. [VideoBar] adds the time line.
 * When the file cannot be played it says so; [onRetry] is for an address that has to be asked for anew.
 */
@Composable
fun Video(video: VideoState, modifier: Modifier = Modifier, poster: String? = null, shape: Shape = Corner.inner, crop: Boolean = false, loop: Boolean = false, muted: Boolean = false, onRetry: (() -> Unit)? = null) {
    video.loop = loop
    video.muted = muted
    DisposableEffect(video) { onDispose(video::close) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { video.pause() }
    LaunchedEffect(video, video.playing) { while (video.playing) { video.tick(); delay(40) } }

    BoxWithConstraints(
        modifier.clip(shape).background(Palette.Ink)
            .clickable(interactionSource = null, indication = null, onClick = video::toggle)
            .semantics { contentDescription = if (video.playing) "หยุดคลิป" else "เล่นคลิป" },
        contentAlignment = Alignment.Center,
    ) {
        val ratio = video.ratio.takeIf { it > 0 } ?: (maxWidth / maxHeight)
        val byWidth = (maxWidth / maxHeight < ratio) != crop
        val size = if (byWidth) Modifier.requiredSize(maxWidth, maxWidth / ratio) else Modifier.requiredSize(maxHeight * ratio, maxHeight)
        // another clip in the same place gets a surface of its own: the old one only tells its first clip about itself
        key(video) {
            AndroidView({ context ->
                TextureView(context).apply { surfaceTextureListener = VideoSurface(video) }
            }, size)
        }
        if (!video.drawn && poster != null) NetImage(poster, Modifier.fillMaxSize(), fill = Palette.Ink)
        if (video.opening) Spinner(size = 32.dp, color = Palette.Card)
        if (video.failed) Column(Modifier.padding(8.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            Text("เล่นคลิปนี้ไม่ได้", color = Palette.Card, style = Type.Sm)
            PillButton("ลองใหม่", onRetry ?: video::play, kind = ButtonKind.Line)
        }
        else if (!video.playing) RoundIconButton("เล่นคลิป", video::play, Modifier.clearAndSetSemantics { }, glyph = Glyph.Play, size = 56.dp)
    }
}

/** the time line of a [Video], for a page that is about the clip */
@Composable
fun VideoBar(video: VideoState, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIconButton(if (video.playing) "หยุดคลิป" else "เล่นคลิป", video::toggle, glyph = if (video.playing) Glyph.Pause else Glyph.Play)
        Slider(
            video.seconds.toFloat(), { video.seek(it.toDouble()) }, "ตำแหน่งในคลิป", Modifier.weight(1f),
            range = 0f..video.length.toFloat().coerceAtLeast(0.1f), step = 0f, valueText = clock(video.seconds), showLabel = false,
        )
    }
}

private class VideoSurface(private val state: VideoState) : TextureView.SurfaceTextureListener {
    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) = state.show(Surface(texture))
    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) {}
    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) {}
    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        state.show(null)
        return true
    }
}
