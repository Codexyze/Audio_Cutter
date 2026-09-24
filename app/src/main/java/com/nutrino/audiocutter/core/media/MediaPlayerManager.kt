package com.nutrino.audiocutter.core.media

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import javax.inject.Inject

class MediaPlayerManager @Inject constructor(private val exoPlayer: ExoPlayer) {

    fun getPlayer(): ExoPlayer {
        return exoPlayer
    }

    fun initializePlayer(uri: Uri) {
        exoPlayer.apply {
            stop()
            clearMediaItems()
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = false
        }
    }

    @OptIn(UnstableApi::class)
    fun setVideoEffects(effects: List<Effect>) {
        exoPlayer.setVideoEffects(effects)
    }

    fun releasePlayer() {
        exoPlayer.apply {
            this.stop()
            this.release()
        }
    }
}
