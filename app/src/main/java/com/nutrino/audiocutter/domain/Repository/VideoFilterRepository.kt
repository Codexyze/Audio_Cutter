package com.nutrino.audiocutter.domain.Repository

import android.net.Uri
import com.nutrino.audiocutter.domain.StateHandeling.ResultState
import com.nutrino.audiocutter.presentation.Utils.VideoFilter
import kotlinx.coroutines.flow.Flow

interface VideoFilterRepository {
    suspend fun applyVideoFilter(
        uri: Uri,
        filter: VideoFilter,
        filename: String
    ): Flow<ResultState<String>>
}
