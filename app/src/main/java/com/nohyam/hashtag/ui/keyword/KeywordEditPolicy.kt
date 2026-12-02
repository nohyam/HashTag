package com.nohyam.hashtag.ui.keyword

/** 해당 작품의 고정 더미 집계만 사용합니다. 전역·개인 선택 목록을 합치지 않습니다. */
internal fun popularWorkKeywords(keywordVotes: Map<String, Int>): List<Pair<String, Int>> =
    keywordVotes.filterValues { it > 0 }.toList().sortedByDescending { it.second }

/** #은 구분자이며 공백은 제거합니다. 반환값은 저장용 이름으로, 표시용 #을 포함하지 않습니다. */
internal fun normalizeKeywords(input: String): List<String> =
    input.split('#')
        .map { it.filterNot(Char::isWhitespace) }
        .filter(String::isNotEmpty)
        .distinct()

internal fun normalizeKeywords(inputs: Collection<String>): List<String> =
    inputs.flatMap { normalizeKeywords(it) }.distinct()

/** 입력 형식은 거부하지 않고 정규화된 고유 이름으로 정책을 검사합니다. 원본은 변경하지 않습니다. */
internal fun keywordSaveError(
    selected: List<String>,
    created: List<String>,
    existing: Collection<String>,
    usedToday: Int
): String? {
    val normalizedSelected = normalizeKeywords(selected)
    val normalizedCreated = normalizeKeywords(created)
    val normalizedExisting = normalizeKeywords(existing).toSet()
    return when {
        normalizedSelected.size > 3 -> "작품당 최대 3개까지 선택할 수 있어요."
        normalizedCreated.any { it in normalizedExisting } -> "이미 존재하는 키워드예요. 기존 키워드를 선택해 주세요."
        normalizedSelected.any { it !in normalizedExisting && it !in normalizedCreated } -> "존재하지 않는 키워드가 선택되었어요."
        usedToday + normalizedCreated.size > 5 -> "신규 키워드는 하루 최대 5개까지 생성할 수 있어요."
        else -> null
    }
}
