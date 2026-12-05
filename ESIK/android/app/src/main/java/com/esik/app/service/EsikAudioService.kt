package com.esik.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class EsikAudioService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this).build().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            setHandleAudioBecomingNoisy(true)
        }
        session = MediaSession.Builder(this, player).build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = session?.player
        when (intent?.action) {
            ACTION_PLAY -> {
                val url = intent.getStringExtra(EXTRA_STREAM_URL)
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
                if (!url.isNullOrBlank()) {
                    val metadata = androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(title).setArtist("EŞİK Canlı Haber Radyosu").build()
                    player?.setMediaItem(MediaItem.Builder().setUri(url).setMediaMetadata(metadata).build())
                    player?.prepare()
                    player?.play()
                }
            }
            ACTION_PAUSE -> player?.pause()
            ACTION_STOP -> {
                player?.stop()
                player?.clearMediaItems()
                stopSelf()
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.let {
            it.player.stop()
            it.player.release()
            it.release()
        }
        session = null
        super.onDestroy()
    }

    companion object {
        private const val ACTION_PLAY = "com.esik.app.action.PLAY_RADIO"
        private const val ACTION_PAUSE = "com.esik.app.action.PAUSE_RADIO"
        private const val ACTION_STOP = "com.esik.app.action.STOP_RADIO"
        private const val EXTRA_STREAM_URL = "com.esik.app.extra.STREAM_URL"
        private const val EXTRA_TITLE = "com.esik.app.extra.STREAM_TITLE"

        fun startPlayback(context: Context, streamUrl: String, title: String) {
            val intent = Intent(context, EsikAudioService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_STREAM_URL, streamUrl)
                putExtra(EXTRA_TITLE, title)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pausePlayback(context: Context) {
            context.startService(Intent(context, EsikAudioService::class.java).setAction(ACTION_PAUSE))
        }

        fun stopPlayback(context: Context) {
            context.startService(Intent(context, EsikAudioService::class.java).setAction(ACTION_STOP))
        }
    }
}