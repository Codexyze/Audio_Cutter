package com.nutrino.audiocutter.presentation.ViewModel

import android.annotation.SuppressLint
import android.net.Uri
import androidx.annotation.OptIn
import androidx.lifecycle.ViewModel
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.nutrino.audiocutter.core.media.MediaPlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MediaPlayerViewModel @Inject constructor(private val mediaPlayerManager: MediaPlayerManager) : ViewModel() {

    fun initializePlayer(uri: Uri) {
        return mediaPlayerManager.initializePlayer(uri)
    }

    fun getPlayer(): ExoPlayer {
        return mediaPlayerManager.getPlayer()
    }

    @OptIn(UnstableApi::class)
    fun setVideoEffects(effects: List<Effect>) {
        mediaPlayerManager.setVideoEffects(effects)
    }

    fun releasePlayer() {
        return mediaPlayerManager.releasePlayer()
    }


    override fun onCleared() {
        mediaPlayerManager.releasePlayer()
    }
}
