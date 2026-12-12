package com.zeyad.musicflow

import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            val widgetRelevant = events.containsAny(
                Player.EVENT_MEDIA_METADATA_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
            )
            if (widgetRelevant) {
                MusicWidget.update(
                    applicationContext,
                    player.mediaMetadata.title?.toString(),
                    player.mediaMetadata.artist?.toString(),
                    player.isPlaying,
                )
            }
        }

        override fun onAudioSessionIdChanged(audioSessionId: Int) = AudioFx.attach(audioSessionId)
    }

    override fun onCreate() {
        super.onCreate()
        AudioFx.init(this)
        val musicAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(musicAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
        player.addListener(playerListener)
        AudioFx.attach(player.audioSessionId)
        session = MediaSession.Builder(this, player).build()
    }

    /** أزرار الودجت بتوصل هنا. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = session?.player
        when (intent?.action) {
            MusicWidget.ACTION_PREVIOUS -> player?.seekToPreviousMediaItem()
            MusicWidget.ACTION_NEXT -> player?.seekToNextMediaItem()
            MusicWidget.ACTION_TOGGLE -> player?.let { if (it.isPlaying) it.pause() else it.play() }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.run {
            player.removeListener(playerListener)
            player.release()
            release()
        }
        session = null
        AudioFx.release()
        MusicWidget.update(applicationContext, null, null, false)
        super.onDestroy()
    }
}
