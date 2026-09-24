package com.nutrino.audiocutter.presentation.ViewModel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutrino.audiocutter.domain.StateHandeling.ResultState
import com.nutrino.audiocutter.domain.StateHandeling.UserLimitState
import com.nutrino.audiocutter.domain.StateHandeling.VideoFilterApplyState
import com.nutrino.audiocutter.domain.UseCases.ApplyVideoFilterUseCase
import com.nutrino.audiocutter.domain.UseCases.userPref.CheckFeatureLimitUseCase
import com.nutrino.audiocutter.domain.UseCases.userPref.IncrementUsageUseCase
import com.nutrino.audiocutter.presentation.Utils.VideoFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class VideoFilterViewModel @Inject constructor(
    private val applyVideoFilterUseCase: ApplyVideoFilterUseCase,
    private val checkFeatureLimitUseCase: CheckFeatureLimitUseCase,
    private val incrementUsageUseCase: IncrementUsageUseCase
) : ViewModel() {

    private val _videoFilterApplyState = MutableStateFlow(VideoFilterApplyState())
    val videoFilterApplyState = _videoFilterApplyState.asStateFlow()

    private val _userLimitState = MutableStateFlow(UserLimitState())
    val userLimitState = _userLimitState.asStateFlow()

    fun applyVideoFilter(
        uri: Uri,
        filter: VideoFilter,
        filename: String
    ) {
        viewModelScope.launch(Dispatchers.Main) {
            checkFeatureLimitUseCase().collect { limitResult ->
                when (limitResult) {
                    is ResultState.Loading -> {
                        _userLimitState.value = UserLimitState(isLoading = true)
                    }
                    is ResultState.Success -> {
                        _userLimitState.value = UserLimitState(isLoading = false, isLimitReached = false)

                        applyVideoFilterUseCase(
                            uri = uri,
                            filter = filter,
                            filename = filename
                        ).collect { result ->
                            when (result) {
                                is ResultState.Loading -> {
                                    _videoFilterApplyState.value = VideoFilterApplyState(isLoading = true)
                                }
                                is ResultState.Success -> {
                                    _videoFilterApplyState.value = VideoFilterApplyState(isLoading = false, data = result.data)
                                    incrementUsageUseCase()
                                }
                                is ResultState.Error -> {
                                    _videoFilterApplyState.value = VideoFilterApplyState(isLoading = false, error = result.message)
                                }
                            }
                        }
                    }
                    is ResultState.Error -> {
                        _userLimitState.value = UserLimitState(isLoading = false, isLimitReached = true, error = limitResult.message)
                    }
                }
            }
        }
    }

    fun resetUserLimitError() {
        _userLimitState.value = UserLimitState(isLimitReached = false, error = null)
    }
}
