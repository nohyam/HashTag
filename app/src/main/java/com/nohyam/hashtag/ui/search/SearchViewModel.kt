package com.nohyam.hashtag.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nohyam.hashtag.data.SearchRepository
import com.nohyam.hashtag.di.MissingTmdbTokenException
import com.nohyam.hashtag.ui.keyword.normalizeKeywords
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: SearchRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(inputSearchState(""))
    val uiState = mutableState.asStateFlow()
    private var requestNumber = 0L
    private var searchJob: Job? = null

    fun onInputChange(input: String) {
        requestNumber++
        searchJob?.cancel()
        mutableState.value = inputSearchState(input)
    }

    fun removeKeyword(keyword: String) = onInputChange(
        uiState.value.keywords.filterNot { it == keyword }.joinToString(" ") { "#$it" }
    )

    fun search() {
        val current = uiState.value
        if (current.mode == SearchMode.Keyword || current.input.isBlank()) return
        val number = ++requestNumber
        searchJob?.cancel()
        val query = current.input.trim()
        mutableState.value = current.copy(submittedQuery = query, results = emptyList(),
            result = SearchResultState.Loading, errorMessage = null)
        searchJob = viewModelScope.launch {
            try {
                val results = repository.searchTitle(query)
                if (number == requestNumber) {
                    mutableState.value = mutableState.value.copy(results = results,
                        result = if (results.isEmpty()) SearchResultState.Empty else SearchResultState.Content)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // Never expose exception messages, request headers or response bodies to UI/logs.
                if (number == requestNumber) {
                    mutableState.value = mutableState.value.copy(result = SearchResultState.Error,
                        errorMessage = if (error is MissingTmdbTokenException)
                            "TMDB 인증 토큰을 설정한 뒤 앱을 다시 빌드해 주세요."
                        else "검색 결과를 불러오지 못했어요. 잠시 후 다시 시도해 주세요.")
                }
            }
        }
    }
}

/** Keyword search is intentionally unavailable until the server-backed AND query exists. */
internal fun inputSearchState(input: String): SearchUiState =
    if (input.trim().startsWith("#")) SearchUiState(
        input = input, mode = SearchMode.Keyword, keywords = normalizeKeywords(input),
        result = SearchResultState.Unavailable
    ) else SearchUiState(input = input)
