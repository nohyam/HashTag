package com.nohyam.hashtag.ui.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun WorkDetailRoute(id: Int, mediaType: String, onBackClick: () -> Unit,
    viewModel: DetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(mediaType, id) { viewModel.load(mediaType, id) }
    WorkDetailScreen(state = state, onBackClick = onBackClick, onRetry = viewModel::retry)
}
