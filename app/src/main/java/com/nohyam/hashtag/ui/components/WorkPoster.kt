package com.nohyam.hashtag.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.nohyam.hashtag.data.model.tmdbPosterUrl

/** Coil's default image client is independent of the authenticated TMDB API client. */
@Composable
fun WorkPoster(path: String?, title: String, modifier: Modifier = Modifier) {
    val url = tmdbPosterUrl(path)
    var loading by remember(url) { mutableStateOf(url != null) }
    var failed by remember(url) { mutableStateOf(false) }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (url != null) AsyncImage(
            model = url, contentDescription = "$title 포스터",
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit,
            onLoading = { loading = true; failed = false },
            onSuccess = { loading = false; failed = false },
            onError = { loading = false; failed = true }
        )
        if (url == null || loading || failed) Text(
            when { url == null -> "포스터 없음"; failed -> "포스터를 불러올 수 없어요"; else -> "포스터 로딩 중" },
            style = MaterialTheme.typography.labelSmall)
    }
}
