package com.nohyam.hashtag.ui.keyword

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nohyam.hashtag.ui.theme.HashTagTheme

/** Future server-backed editor state. Null counts mean unavailable, never an invented zero. */
data class KeywordEditUiState(
    val title: String = "키워드 선택·관리",
    val available: Boolean = false,
    val selected: List<String> = emptyList(),
    val popular: Map<String, Int> = emptyMap(),
    val matches: List<String> = emptyList(),
    val pending: List<String> = emptyList(),
    val input: String = "",
    val usedToday: Int? = null,
    val saving: Boolean = false,
    val confirmExit: Boolean = false,
    val message: String? = null
)

/** No navigation destination or local persistence. A future Route owns edits and server operations. */
@Composable
fun KeywordEditScreen(
    state: KeywordEditUiState,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    onInputChange: (String) -> Unit,
    onToggleKeyword: (String) -> Unit,
    onCreateKeyword: () -> Unit,
    onCancelCreation: (String) -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onContinueEditing: () -> Unit
) {
    val editable = state.available && !state.saving
    BackHandler(enabled = !state.saving, onBack = onBackClick)
    Scaffold(modifier.fillMaxSize().imePadding()) { padding ->
        Column(Modifier.padding(padding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBackClick, enabled = !state.saving) { Text("‹ 뒤로 가기") }
                Text(state.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    if (!state.available) Text("키워드 데이터 연결을 준비하고 있어요.")
                    Text(if (state.available) "내가 선택한 키워드 ${state.selected.size}/3" else "내가 선택한 키워드 · 준비 중",
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("작품당 0~3개를 선택할 수 있어요.")
                }
                items(state.selected, key = { "selected:$it" }) {
                    KeywordOption(it, true, "선택 해제", editable) { onToggleKeyword(it) }
                }
                item { Text("해당 작품의 인기 키워드", style = MaterialTheme.typography.titleMedium) }
                items(popularWorkKeywords(state.popular), key = { "popular:${it.first}" }) { (keyword, count) ->
                    KeywordOption(keyword, keyword in state.selected, "${count}명 선택", editable) { onToggleKeyword(keyword) }
                }
                item {
                    OutlinedTextField(value = state.input, onValueChange = onInputChange, enabled = editable,
                        modifier = Modifier.fillMaxWidth(), label = { Text("기존 키워드 검색 / 신규 입력") },
                        supportingText = { Text("여러 키워드는 #으로 구분하고 내부 공백은 자동 제거됩니다.") })
                }
                items(state.matches, key = { "match:$it" }) {
                    KeywordOption(it, it in state.selected, "기존 키워드", editable) { onToggleKeyword(it) }
                }
                item {
                    Text(state.usedToday?.let { "오늘 ${it}/5개 생성" } ?: "신규 생성 사용량 · 연결 준비 중")
                    Text("한국 시간 자정 기준 하루 최대 5개 · 기존 키워드 선택은 제외", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onCreateKeyword, enabled = editable && state.usedToday != null && state.input.isNotBlank()) {
                        Text("신규 키워드 임시 추가")
                    }
                }
                if (state.pending.isNotEmpty()) item { Text("저장 예정 신규 키워드", fontWeight = FontWeight.Bold) }
                items(state.pending, key = { "pending:$it" }) { keyword ->
                    Column {
                        KeywordOption(keyword, keyword in state.selected, "신규 · 저장 전", editable) { onToggleKeyword(keyword) }
                        TextButton(onClick = { onCancelCreation(keyword) }, enabled = editable) { Text("임시 생성 취소") }
                    }
                }
                item { Text("내가 생성한 키워드 목록은 추후 제공됩니다.", style = MaterialTheme.typography.bodySmall) }
            }
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.message?.let { Text(it) }
                Text("입력만 한 내용은 저장되지 않습니다. 먼저 선택하거나 임시 추가해 주세요.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = onSave, enabled = editable, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.saving) "저장 중…" else "저장")
                }
            }
        }
    }
    if (state.confirmExit && !state.saving) AlertDialog(
        onDismissRequest = onContinueEditing,
        title = { Text("변경 사항을 저장하지 않고 나갈까요?") },
        text = { Text("저장하지 않은 편집 내용은 취소됩니다.") },
        confirmButton = { TextButton(onClick = onDiscard) { Text("나가기") } },
        dismissButton = { TextButton(onClick = onContinueEditing) { Text("계속 편집") } }
    )
}

@Composable
private fun KeywordOption(keyword: String, selected: Boolean, description: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, enabled = enabled, shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Text("${if (selected) "✓ " else ""}#$keyword", fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview(showBackground = true, name = "키워드 연결 준비 중")
@Composable
private fun KeywordEditPreview() {
    HashTagTheme {
        KeywordEditScreen(KeywordEditUiState(), onBackClick = {}, onInputChange = {}, onToggleKeyword = {},
            onCreateKeyword = {}, onCancelCreation = {}, onSave = {}, onDiscard = {}, onContinueEditing = {})
    }
}
