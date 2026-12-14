package com.nohyam.hashtag.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import com.nohyam.hashtag.ui.components.WorkPoster
import com.nohyam.hashtag.data.model.MediaType
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nohyam.hashtag.ui.theme.HashTagTheme

@Composable
fun WorkDetailScreen(
    state: DetailUiState,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onRetry: () -> Unit = {}
) {
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBackClick) { Text("‹ 뒤로 가기") }
                Text("작품 상세", style = MaterialTheme.typography.titleLarge)
            }
            if (state !is DetailUiState.Content) {
                Column(Modifier.fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    when (state) {
                        DetailUiState.Loading -> { CircularProgressIndicator(); Text("작품 정보를 불러오는 중이에요.") }
                        DetailUiState.NotFound -> Text("작품을 찾을 수 없어요.")
                        is DetailUiState.Error -> {
                            Text(state.message)
                            if (state.canRetry) Button(onClick = onRetry) { Text("다시 시도") }
                        }
                        is DetailUiState.Content -> Unit
                    }
                }
                return@Column
            }
            val work = state.work
            LazyColumn(
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "info") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            WorkPoster(work.posterPath, work.title, Modifier.fillMaxSize())
                        }
                        Text(work.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("${work.mediaType.label} · ${work.year?.let { "${it}년" } ?: "연도 정보 없음"} ${if (work.mediaType == MediaType.MOVIE) "개봉" else "첫 방영"}")
                        Text("작품 정보: TMDB", style = MaterialTheme.typography.bodySmall)
                    }
                }
                item(key = "synopsis") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("줄거리", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(work.overview ?: "등록된 줄거리가 없어요.", style = MaterialTheme.typography.bodyLarge)
                    }
                }
                item(key = "heading") {
                    Text("작품 키워드", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("키워드 데이터 연결을 준비하고 있어요.")
                }
                item(key = "actions") {
                    Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
                        Text("키워드 선택·관리 · 준비 중")
                    }
                }

            }
        }
    }

}

@Preview(showBackground = true, name = "상세 로딩")
@Composable
private fun MovieDetailPreview() {
    HashTagTheme(dynamicColor = false) { WorkDetailScreen(state = DetailUiState.Loading) }
}

@Preview(showBackground = true, name = "작품 없음 · 다크")
@Composable
private fun DramaDetailPreview() {
    HashTagTheme(darkTheme = true, dynamicColor = false) { WorkDetailScreen(state = DetailUiState.NotFound) }
}
