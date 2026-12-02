package com.nohyam.hashtag.ui.keyword

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class KeywordEditPolicyTest {
    @Test
    fun popularKeywordsExcludeZeroCountsAndSortDescending() {
        val votes = linkedMapOf("반전" to 2, "신규" to 0, "몰입감" to 10, "힐링" to 1)
        assertEquals(listOf("몰입감" to 10, "반전" to 2, "힐링" to 1), popularWorkKeywords(votes))
        assertEquals(0, votes["신규"])
    }

    @Test
    fun workWithoutVotesHasNoPopularKeywords() {
        assertEquals(emptyList<Pair<String, Int>>(), popularWorkKeywords(emptyMap()))
        assertEquals(emptyList<Pair<String, Int>>(), popularWorkKeywords(mapOf("신규" to 0)))
    }

    @Test
    fun globalKeywordsRemainSelectableWithoutBecomingPopularOnAnotherWork() {
        val currentWork = mapOf("반전" to 3, "신규" to 0)
        val anotherWork = mapOf("힐링" to 20)
        val global = normalizeKeywords(currentWork.keys + anotherWork.keys + listOf("전역키워드"))
        assertEquals(listOf("반전" to 3), popularWorkKeywords(currentWork))
        // 인기 목록 필터링은 전역 목록을 삭제하거나 선택 제한에 영향을 주지 않습니다.
        assertEquals(listOf("반전", "신규", "힐링", "전역키워드"), global)
        assertNull(keywordSaveError(listOf("신규", "힐링", "전역키워드"), emptyList(), global, 5))
    }

    @Test
    fun normalizesSpacesAndDeduplicatesHashtags() {
        assertEquals(listOf("시간여행", "가족애"), normalizeKeywords("#시간 여행 #가족\t애 #시간여행 ##"))
        assertEquals(emptyList<String>(), normalizeKeywords(" # # "))
    }

    @Test
    fun emptySelectionAndExistingSelectionsDoNotConsumeQuota() {
        assertNull(keywordSaveError(emptyList(), emptyList(), listOf("반전"), 5))
        assertNull(keywordSaveError(listOf("반전"), emptyList(), listOf("반전"), 5))
    }

    @Test
    fun combinedSelectionCannotExceedThree() {
        assertNotNull(keywordSaveError(listOf("반전", "힐링", "가족애", "감동"), listOf("감동"), listOf("반전", "힐링", "가족애"), 0))
        assertNull(keywordSaveError(listOf("반전", "힐링", "감동"), listOf("감동"), listOf("반전", "힐링"), 0))
    }

    @Test
    fun dailyQuotaCountsOnlyNewKeywords() {
        assertNull(keywordSaveError(listOf("반전", "새키워드"), listOf("새키워드"), listOf("반전"), 4))
        assertNotNull(keywordSaveError(listOf("새키워드"), listOf("새키워드"), emptyList(), 5))
    }

    @Test
    fun cannotCreateExistingKeywordsButDeduplicatesNewInput() {
        assertNotNull(keywordSaveError(listOf("시간여행"), listOf("시간여행"), listOf("시간여행"), 0))
        assertNull(keywordSaveError(listOf("새키워드"), listOf("새키워드", "#새 키워드"), emptyList(), 4))
    }

    @Test
    fun acceptsFormattedInputButRejectsUnknownSelections() {
        assertNull(keywordSaveError(listOf("시간 여행"), listOf("#시간 여행"), emptyList(), 0))
        assertNotNull(keywordSaveError(listOf("없는키워드"), emptyList(), emptyList(), 0))
    }

    @Test
    fun similarKeywordsCanBeCreatedAndUnselectedNewKeywordsStillCount() {
        assertNull(keywordSaveError(listOf("시간여행물"), listOf("시간여행물"), listOf("시간여행"), 4))
        assertNotNull(keywordSaveError(emptyList(), listOf("새키워드"), emptyList(), 5))
    }

    @Test
    fun allRequestedInputFormsProduceCanonicalNames() {
        listOf("반전", "#반전", "반 전", "#반 전").forEach { input ->
            assertEquals(listOf("반전"), normalizeKeywords(input))
            assertNull(keywordSaveError(listOf(input), listOf(input), emptyList(), 0))
        }
        listOf("시간 여행", "#시간 여행").forEach { input ->
            assertEquals(listOf("시간여행"), normalizeKeywords(input))
        }
        assertEquals(listOf("반전", "몰입감"), normalizeKeywords("#반전 #몰입감"))
    }

    @Test
    fun existingDuplicatesAreComparedAfterNormalization() {
        listOf("반전", "#반전", "반 전", "#반 전").forEach { input ->
            assertNotNull(keywordSaveError(listOf(input), listOf(input), listOf("#반 전"), 0))
            assertNull(keywordSaveError(listOf(input), emptyList(), listOf("#반 전"), 5))
        }
    }

    @Test
    fun selectionLimitCountsNormalizedUniqueNames() {
        val existing = listOf("반전", "몰입감", "힐링", "감동")
        assertNull(keywordSaveError(listOf("반전", "#반 전", "#몰입 감 #힐 링"), emptyList(), existing, 5))
        assertNotNull(keywordSaveError(listOf("#반전 #몰입감 #힐링 #감동"), emptyList(), existing, 0))
    }

    @Test
    fun creationLimitCountsNormalizedUniqueNames() {
        assertNull(keywordSaveError(emptyList(), listOf("반전", "#반 전"), emptyList(), 4))
        assertNotNull(keywordSaveError(emptyList(), listOf("#반 전 #몰입 감"), emptyList(), 4))
        assertNull(keywordSaveError(emptyList(), listOf("#하나 #둘 #셋 #넷 #다섯"), emptyList(), 0))
        assertNotNull(keywordSaveError(emptyList(), listOf("#하나 #둘 #셋 #넷 #다섯 #여섯"), emptyList(), 0))
    }

    @Test
    fun savePayloadHasNoFormattingAndValidationDoesNotMutateDraft() {
        val draft = arrayListOf("#반 전", "반전", "#시간 여행")
        val before = draft.toList()
        assertEquals(listOf("반전", "시간여행"), normalizeKeywords(draft))
        assertNull(keywordSaveError(draft, draft, emptyList(), 0))
        assertEquals(before, draft)
    }
}
