package com.nohyam.hashtag.ui.search

import com.nohyam.hashtag.data.model.SearchWork

enum class SearchMode { Title, Keyword }
enum class SearchResultState { Idle, Loading, Content, Empty, Error, Unavailable }

data class SearchUiState(
    val input: String = "",
    val mode: SearchMode = SearchMode.Title,
    val submittedQuery: String = "",
    val keywords: List<String> = emptyList(),
    val results: List<SearchWork> = emptyList(),
    val result: SearchResultState = SearchResultState.Idle,
    val errorMessage: String? = null
)
