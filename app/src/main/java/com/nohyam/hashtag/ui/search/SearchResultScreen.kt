package com.nohyam.hashtag.ui.search

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nohyam.hashtag.data.model.MediaType
import com.nohyam.hashtag.data.model.SearchWork
import com.nohyam.hashtag.ui.theme.HashTagTheme
import com.nohyam.hashtag.ui.components.WorkPoster

@Composable
fun SearchResultScreen(
    modifier: Modifier = Modifier,
    uiState: SearchUiState = SearchUiState(),
    onInputChange: (String) -> Unit = {},
    onSearch: () -> Unit = {},
    onRemoveKeyword: (String) -> Unit = {},
    onBackClick: () -> Unit = {},
    onWorkClick: (SearchWork) -> Unit = {}
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val query = uiState.input
    val searchText = query.trim()
    val isKeywordSearch = uiState.mode == SearchMode.Keyword
    val keywords = uiState.keywords
    val results = uiState.results
    val state = uiState.result

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        onBackClick()
                    },
                    modifier = Modifier.semantics { contentDescription = "뒤로 가기" }
                ) {
                    val color = MaterialTheme.colorScheme.onSurface
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val start = Offset(size.width * 0.2f, size.height * 0.5f)
                        val stroke = 2.dp.toPx()
                        drawLine(color, start, Offset(size.width * 0.8f, size.height * 0.5f), stroke, StrokeCap.Round)
                        drawLine(color, start, Offset(size.width * 0.5f, size.height * 0.2f), stroke, StrokeCap.Round)
                        drawLine(color, start, Offset(size.width * 0.5f, size.height * 0.8f), stroke, StrokeCap.Round)
                    }
                }
                Text("작품 검색", style = MaterialTheme.typography.titleLarge)
            }
            OutlinedTextField(
                value = query,
                onValueChange = onInputChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                label = { Text("제목 또는 #키워드 검색") },
                placeholder = { Text("예: 우리의 또는 #반전 #몰입감") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide(); onSearch() })
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isKeywordSearch) {
                    item(key = "keywords") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                keywords.forEach { keyword ->
                                    KeywordChip(keyword = keyword, onRemove = {
                                        onRemoveKeyword(keyword)
                                    })
                                }
                            }
                            Text(
                                text = "키워드 검색은 준비 중이에요.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item(key = "searchResult") {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isKeywordSearch || uiState.submittedQuery.isBlank()) "검색 결과" else "‘${uiState.submittedQuery}’ 제목 검색 결과",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when (state) {
                                SearchResultState.Content, SearchResultState.Empty -> "작품 ${results.size}개 · TMDB 첫 페이지"
                                SearchResultState.Unavailable -> "키워드 검색 준비 중"
                                SearchResultState.Idle -> "제목을 입력한 뒤 키보드 검색을 눌러 주세요."
                                SearchResultState.Loading -> "검색 중"
                                SearchResultState.Error -> "검색 오류"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (state == SearchResultState.Loading || state == SearchResultState.Error) {
                    item(key = "status") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = if (state == SearchResultState.Error) {
                                MaterialTheme.colorScheme.errorContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                if (state == SearchResultState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.semantics {
                                            contentDescription = "검색 결과 로딩 중"
                                        }
                                    )
                                }
                                Text(
                                    text = if (state == SearchResultState.Loading) {
                                        "작품을 찾고 있어요. 잠시만 기다려 주세요."
                                    } else {
                                        uiState.errorMessage ?: "검색 결과를 불러오지 못했어요."
                                    },
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                if (state == SearchResultState.Error) {
                                    TextButton(onClick = onSearch) { Text("다시 시도") }
                                }
                            }
                        }
                    }
                    return@LazyColumn
                }
                if (results.isEmpty()) {
                    item(key = "empty") {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Text(
                                text = when {
                                    state == SearchResultState.Unavailable -> "키워드 데이터 연결을 준비하고 있어요. 지금은 제목으로 검색해 주세요."
                                    searchText.isBlank() -> "찾고 싶은 작품의 제목을 입력해 주세요."
                                    state == SearchResultState.Idle -> "키보드 검색을 눌러 제목을 검색해 주세요."
                                    !isKeywordSearch -> "첫 페이지에 표시할 영화·TV 결과가 없어요."
                                    isKeywordSearch && keywords.isEmpty() -> "# 뒤에 키워드를 입력해 주세요."
                                    else -> "일치하는 작품이 없어요.\n다른 검색어를 입력하거나 키워드를 줄여 보세요."
                                },
                                modifier = Modifier.padding(24.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
                items(results, key = { it.key }) { work ->
                    WorkResultCard(work = work, onClick = {
                        keyboardController?.hide()
                        onWorkClick(work)
                    })
                }
            }
        }
    }
}

@Composable
private fun KeywordChip(keyword: String, onRemove: () -> Unit) {
    val iconColor = MaterialTheme.colorScheme.onSecondaryContainer
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = iconColor
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "#$keyword",
                modifier = Modifier.padding(start = 16.dp),
                style = MaterialTheme.typography.labelLarge
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.semantics { contentDescription = "$keyword 키워드 삭제" }
            ) {
                Canvas(modifier = Modifier.size(16.dp)) {
                    val inset = 3.dp.toPx()
                    val stroke = 1.8.dp.toPx()
                    drawLine(
                        iconColor,
                        Offset(inset, inset),
                        Offset(size.width - inset, size.height - inset),
                        stroke,
                        StrokeCap.Round
                    )
                    drawLine(
                        iconColor,
                        Offset(size.width - inset, inset),
                        Offset(inset, size.height - inset),
                        stroke,
                        StrokeCap.Round
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkResultCard(work: SearchWork, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier
                    .width(80.dp)
                    .height(120.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                WorkPoster(work.posterPath, work.title, Modifier.fillMaxSize())
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    work.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${work.mediaType.label} · ${work.year?.let { "${it}년" } ?: "연도 정보 없음"} ${if (work.mediaType == MediaType.MOVIE) "개봉" else "방영"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

            }
        }
    }
}

@Preview(showBackground = true, name = "제목 검색")
@Composable
private fun TitleSearchPreview() {
    HashTagTheme(dynamicColor = false) { SearchResultScreen(uiState = SearchUiState(input = "우리")) }
}

@Preview(showBackground = true, name = "키워드 AND 검색")
@Composable
private fun KeywordSearchPreview() {
    HashTagTheme(dynamicColor = false) { SearchResultScreen(uiState = inputSearchState("#반전 #몰입감")) }
}

@Preview(showBackground = true, name = "키워드 검색 · 다크")
@Composable
private fun DarkKeywordSearchPreview() {
    HashTagTheme(
        darkTheme = true,
        dynamicColor = false
    ) { SearchResultScreen(uiState = inputSearchState("#힐링")) }
}

@Preview(showBackground = true, name = "검색 결과 없음")
@Composable
private fun EmptySearchPreview() {
    HashTagTheme(dynamicColor = false) { SearchResultScreen(uiState = inputSearchState("#없는키워드")) }
}

@Preview(showBackground = true, name = "검색 중")
@Composable
private fun LoadingSearchPreview() {
    HashTagTheme(dynamicColor = false) {
        SearchResultScreen(uiState = SearchUiState(input = "우리", submittedQuery = "우리", result = SearchResultState.Loading))
    }
}

@Preview(showBackground = true, name = "검색 오류")
@Composable
private fun ErrorSearchPreview() {
    HashTagTheme(dynamicColor = false) {
        SearchResultScreen(uiState = SearchUiState(input = "우리", submittedQuery = "우리", result = SearchResultState.Error))
    }
}
