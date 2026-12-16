package com.edity.app.editor.room

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/** A call, another player or headphones pulled out stop the clip; so does leaving the app, which also saves */
@Composable
internal fun SoundBreaks(model: EditorModel) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(AudioManager::class.java) }
    val focus = remember(model) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MOVIE).build())
            .setOnAudioFocusChangeListener { if (it < 0) model.pause() }.build()
    }
    LaunchedEffect(model.playing) { if (model.playing) audio.requestAudioFocus(focus) else audio.abandonAudioFocusRequest(focus) }
    DisposableEffect(model) {
        val unplugged = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) = model.pause() }
        ContextCompat.registerReceiver(context, unplugged, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(unplugged); audio.abandonAudioFocusRequest(focus); model.pause(); model.saveNow() }
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, model) {
        val watch = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) { model.pause(); model.endGesture(); model.saveNow() } }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch) }
    }
}
