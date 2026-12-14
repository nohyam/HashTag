package com.nohyam.hashtag.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nohyam.hashtag.data.WorkDetailRepository
import com.nohyam.hashtag.data.model.MediaType
import com.nohyam.hashtag.di.MissingTmdbTokenException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(private val repository: WorkDetailRepository) :
    ViewModel() {
    private val state = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState = state.asStateFlow()
    private var currentKey: Pair<String, Int>? = null
    private var job: Job? = null
    private var requestNumber = 0L

    fun load(mediaType: String, id: Int) {
        val key = mediaType to id
        if (currentKey == key) return // Includes recomposition/rotation and failed states; retry is explicit.
        currentKey = key
        request(mediaType, id)
    }

    fun retry() {
        if (state.value !is DetailUiState.Error || !(state.value as DetailUiState.Error).canRetry) return
        currentKey?.let { request(it.first, it.second) }
    }

    private fun request(mediaType: String, id: Int) {
        val number = ++requestNumber
        job?.cancel()
        val type = MediaType.entries.find { it.routeValue == mediaType }
        if (type == null || id <= 0) {
            state.value = DetailUiState.Error("올바르지 않은 작품 정보예요.", false)
            return
        }
        state.value = DetailUiState.Loading
        job = viewModelScope.launch {
            try {
                val work = repository.getDetail(type, id)
                if (number == requestNumber) state.value = DetailUiState.Content(work)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (number == requestNumber) state.value = when {
                    error is HttpException && error.code() == 404 -> DetailUiState.NotFound
                    error is MissingTmdbTokenException -> DetailUiState.Error(
                        "TMDB 인증 설정 후 앱을 다시 빌드해 주세요.",
                        false
                    )

                    error is HttpException && error.code() in listOf(401, 403) ->
                        DetailUiState.Error("TMDB 인증 설정을 확인해 주세요.", false)

                    error is HttpException && error.code() == 500 ->
                        DetailUiState.Error(
                            "서버에 문제가 발생했어요. 잠시 후 다시 시도해 주세요."
                        )

                    else -> DetailUiState.Error("작품 정보를 불러오지 못했어요. 다시 시도해 주세요.")
                }
            }
        }
    }
}
