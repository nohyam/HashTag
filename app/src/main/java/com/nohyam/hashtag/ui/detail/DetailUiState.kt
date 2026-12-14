package com.nohyam.hashtag.ui.detail

import com.nohyam.hashtag.data.model.WorkDetail

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Content(val work: WorkDetail) : DetailUiState
    data object NotFound : DetailUiState
    data class Error(val message: String, val canRetry: Boolean = true) : DetailUiState
}
