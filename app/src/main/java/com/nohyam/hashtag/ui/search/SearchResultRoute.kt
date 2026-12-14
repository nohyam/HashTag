package com.nohyam.hashtag.ui.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SearchResultRoute(
    onBackClick: () -> Unit,
    onWorkClick: (Int, String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SearchResultScreen(
        uiState = state,
        onInputChange = viewModel::onInputChange,
        onSearch = viewModel::search,
        onRemoveKeyword = viewModel::removeKeyword,
        onBackClick = onBackClick,
        onWorkClick = { onWorkClick(it.id, it.mediaType.routeValue) }
    )
}
