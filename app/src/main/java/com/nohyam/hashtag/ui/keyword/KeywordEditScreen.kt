package com.nohyam.hashtag.ui.keyword

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nohyam.hashtag.ui.sample.sampleWorks
import com.nohyam.hashtag.ui.theme.HashTagTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@SuppressLint("MutableCollectionMutableState")
@Composable
fun KeywordEditScreen(
    id: Int,
    mediaType: String,
    modifier: Modifier = Modifier,
    savedSelection: List<String>? = null,
    createdKeywords: List<String> = emptyList(),
    usedToday: Int = 0,
    initiallyFailSave: Boolean = false,
    onBackClick: () -> Unit = {},
    onSave: (selected: List<String>, created: List<String>) -> Boolean = { _, _ -> true }
) {
    val work = sampleWorks.find { it.id == id && it.mediaType == mediaType }
    val initial = normalizeKeywords(savedSelection.orEmpty())
    val existing = normalizeKeywords(sampleWorks.flatMap { it.keywordVotes.keys } + createdKeywords)
    var selected by rememberSaveable(id, mediaType) { mutableStateOf(ArrayList(initial)) }
    var pending by rememberSaveable(id, mediaType) { mutableStateOf(arrayListOf<String>()) }
    var input by rememberSaveable(id, mediaType) { mutableStateOf("") }
    var message by rememberSaveable(id, mediaType) { mutableStateOf<String?>(null) }
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    var failSave by rememberSaveable { mutableStateOf(initiallyFailSave) }
    // 코루틴이 취소된 뒤 저장 중 상태로 복원되지 않도록 이 플래그는 저장하지 않습니다.
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val dirty = selected.toSet() != initial.toSet() || pending.isNotEmpty() || input.isNotBlank()
    val goBack: () -> Unit = {
        if (!saving) {
            if (dirty) confirmExit = true else onBackClick()
        }
    }
    BackHandler(onBack = goBack)

    fun toggle(keyword: String) {
        message = null
        when {
            keyword in selected -> selected = ArrayList(selected - keyword)
            selected.size >= 3 -> message = "작품당 최대 3개까지 선택할 수 있어요. 먼저 선택을 해제해 주세요."
            else -> selected = ArrayList(selected + keyword)
        }
    }

    val tokens = normalizeKeywords(input)
    val matches = existing.filter { keyword ->
        tokens.isNotEmpty() && tokens.any {
            keyword.contains(
                it,
                ignoreCase = true
            )
        }
    }

    Scaffold(modifier = modifier
        .fillMaxSize()
        .imePadding()) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = goBack, enabled = !saving) { Text("‹ 뒤로 가기") }
                Text(
                    work?.title ?: "작품 없음",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
            }
            if (work == null) {
                Text("작품을 찾을 수 없어요.", modifier = Modifier.padding(24.dp))
                return@Column
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        "내가 선택한 키워드 ${selected.size}/3",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "0~3개 선택할 수 있어요. 저장 전 변경은 임시 상태입니다.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (selected.isEmpty()) item { Text("선택한 키워드가 없어요.") }
                items(selected.toList(), key = { "selected:$it" }) { keyword ->
                    KeywordOption(keyword, true, "선택 해제", !saving) { toggle(keyword) }
                }
                item {
                    Text(
                        "해당 작품의 인기 키워드",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(
                    popularWorkKeywords(work.keywordVotes),
                    key = { "popular:${it.first}" }) { (keyword, count) ->
                    KeywordOption(keyword, keyword in selected, "${count}명 선택", !saving) {
                        toggle(
                            keyword
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = input, onValueChange = { input = it; message = null },
                        enabled = !saving, modifier = Modifier.fillMaxWidth(),
                        label = { Text("기존 키워드 검색 / 신규 입력") },
                        placeholder = { Text("#시간 여행 #가족 애") },
                        supportingText = { Text("# 없이도 입력할 수 있어요. 여러 키워드는 #으로 구분하고 내부 공백은 자동 제거됩니다.") }
                    )
                }
                if (tokens.isNotEmpty()) {
                    item { Text("기존 키워드 검색 결과 ${matches.size}개") }
                    items(matches, key = { "match:$it" }) { keyword ->
                        KeywordOption(keyword, keyword in selected, "기존 키워드", !saving) {
                            toggle(
                                keyword
                            )
                        }
                    }
                }
                item {
                    Text("오늘 ${usedToday}/5개 생성 · 저장 예정 ${pending.size}개")
                    Text(
                        "한국 시간 00:00~다음 날 00:00 기준 · 날짜 이력 없는 더미 사용량",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        enabled = !saving && tokens.isNotEmpty(),
                        onClick = {
                            val duplicates = tokens.filter { it in existing || it in pending }
                            message = when {
                                duplicates.isNotEmpty() -> "${duplicates.joinToString { "#$it" }}은 이미 존재해요. 기존/저장 예정 목록에서 선택해 주세요."
                                (selected + tokens).distinct().size > 3 -> "신규 키워드도 선택 한도에 포함돼요. 작품당 최대 3개까지 선택할 수 있어요."
                                usedToday + pending.size + tokens.size > 5 -> "신규 키워드는 하루 최대 5개까지 생성할 수 있어요. 기존 키워드 선택에는 제한이 없어요."
                                else -> {
                                    pending = ArrayList(pending + tokens)
                                    selected = ArrayList(selected + tokens)
                                    input = ""
                                    "임시 추가했어요. 저장 성공 시에만 생성 횟수가 증가합니다."
                                }
                            }
                        }
                    ) { Text("신규 키워드 임시 추가") }
                }
                if (pending.isNotEmpty()) {
                    item { Text("저장 예정 신규 키워드", fontWeight = FontWeight.Bold) }
                    items(pending.toList(), key = { "pending:$it" }) { keyword ->
                        Column {
                            KeywordOption(
                                keyword,
                                keyword in selected,
                                "신규 · 저장 전",
                                !saving
                            ) { toggle(keyword) }
                            TextButton(enabled = !saving, onClick = {
                                pending = ArrayList(pending - keyword)
                                selected = ArrayList(selected - keyword)
                            }) { Text("임시 생성 취소") }
                        }
                    }
                    item {
                        Text(
                            "선택을 해제해도 신규 생성은 저장됩니다. 생성도 취소하려면 ‘임시 생성 취소’를 누르세요.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("더미 저장 실패 시뮬레이션", modifier = Modifier.weight(1f))
                        Switch(
                            checked = failSave,
                            enabled = !saving,
                            onCheckedChange = { failSave = it })
                    }
                    Text(
                        "서버·DB 저장 없이 앱의 로컬 더미 값만 변경합니다.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                Text(
                    "입력만 한 내용은 저장되지 않습니다. 먼저 선택하거나 임시 추가해 주세요.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    modifier = Modifier.fillMaxWidth(), enabled = !saving,
                    onClick = {
                        if (!saving) {
                            val selectedToSave = normalizeKeywords(selected)
                            val createdToSave = normalizeKeywords(pending)
                            val error =
                                keywordSaveError(selectedToSave, createdToSave, existing, usedToday)
                            if (error != null) message = error else {
                                saving = true
                                message = null
                                scope.launch {
                                    try {
                                        delay(500.milliseconds) // 실제 요청 대신 더미 저장 대기 시간
                                        if (failSave || !onSave(selectedToSave, createdToSave)) {
                                            message = "저장하지 못했어요. 편집 내용은 유지됩니다. 다시 시도해 주세요."
                                        } else {
                                            onBackClick()
                                        }
                                    } finally {
                                        saving = false
                                    }
                                }
                            }
                        }
                    }
                ) { Text(if (saving) "저장 중…" else "저장") }
            }
        }
    }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("변경 사항을 저장하지 않고 나갈까요?") },
            text = { Text("임시 선택과 신규 생성은 취소되며 생성 횟수는 변경되지 않습니다.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmExit = false; onBackClick()
                }) { Text("나가기") }
            },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("계속 편집") } }
        )
    }
}

@Composable
private fun KeywordOption(
    keyword: String,
    selected: Boolean,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(Modifier
            .fillMaxWidth()
            .padding(12.dp)) {
            Text("${if (selected) "✓ " else ""}#$keyword", fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Preview(showBackground = true, name = "키워드 편집")
@Composable
private fun KeywordEditPreview() {
    HashTagTheme { KeywordEditScreen(id = 1, mediaType = "movie") }
}

@Preview(showBackground = true, name = "저장 실패 시뮬레이션")
@Composable
private fun KeywordFailurePreview() {
    HashTagTheme { KeywordEditScreen(id = 1, mediaType = "movie", initiallyFailSave = true) }
}

@Preview(showBackground = true, name = "선택·생성 한도")
@Composable
private fun KeywordLimitPreview() {
    HashTagTheme {
        KeywordEditScreen(
            id = 1,
            mediaType = "movie",
            savedSelection = listOf("반전", "몰입감", "스릴러"),
            usedToday = 5
        )
    }
}
