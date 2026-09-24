package com.nutrino.audiocutter.domain.UseCases

import android.net.Uri
import com.nutrino.audiocutter.domain.Repository.VideoFilterRepository
import com.nutrino.audiocutter.domain.StateHandeling.ResultState
import com.nutrino.audiocutter.presentation.Utils.VideoFilter
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ApplyVideoFilterUseCase @Inject constructor(
    private val repository: VideoFilterRepository
) {
    suspend operator fun invoke(
        uri: Uri,
        filter: VideoFilter,
        filename: String
    ): Flow<ResultState<String>> {
        return repository.applyVideoFilter(uri = uri, filter = filter, filename = filename)
    }
}
