package com.nohyam.hashtag.ui.search

import com.nohyam.hashtag.data.SearchRepository
import com.nohyam.hashtag.data.remote.*
import com.nohyam.hashtag.di.MissingTmdbTokenException
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setup() { Dispatchers.setMain(dispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }

    private fun model(block: suspend (String) -> TmdbSearchResponse): SearchViewModel =
        SearchViewModel(SearchRepository(object : TmdbApi {
            override suspend fun search(query: String, language: String, includeAdult: Boolean, page: Int) = block(query)
        }))
    private fun result(title: String) = TmdbSearchResponse(listOf(TmdbSearchItem(1, "movie", title)))

    @Test fun onlySearchActionCallsApiAndPreservesInternalSpaces() = runTest(dispatcher) {
        val queries = mutableListOf<String>()
        val vm = model { queries += it; result(it) }
        vm.onInputChange(" 시간 여행 ")
        runCurrent()
        assertTrue(queries.isEmpty())
        assertEquals(SearchResultState.Idle, vm.uiState.value.result)
        vm.search()
        assertEquals(SearchResultState.Loading, vm.uiState.value.result)
        runCurrent()
        assertEquals(listOf("시간 여행"), queries)
        assertEquals(SearchResultState.Content, vm.uiState.value.result)
    }

    @Test fun emptyInputDoesNotCallApi() = runTest(dispatcher) {
        val vm = model { error("Must not request") }
        vm.onInputChange("   "); vm.search(); runCurrent()
        assertEquals(SearchResultState.Idle, vm.uiState.value.result)
    }

    @Test fun lateNonCancellableResponseCannotOverwriteLatest() = runTest(dispatcher) {
        var staleResponse: Continuation<TmdbSearchResponse>? = null
        val vm = model { query ->
            // Deliberately ignores cancellation to exercise the request-number guard itself.
            if (query == "A") suspendCoroutine { staleResponse = it } else result(query)
        }
        vm.onInputChange("A"); vm.search(); runCurrent()
        vm.onInputChange("B"); vm.search(); runCurrent()
        staleResponse!!.resume(result("A"))
        runCurrent()
        assertEquals("B", vm.uiState.value.results.single().title)
        assertEquals("B", vm.uiState.value.submittedQuery)
    }

    @Test fun keywordModeRejectsLateTitleResponseAndRemainsUnavailable() = runTest(dispatcher) {
        var calls = 0
        val vm = model { calls++; withContext(NonCancellable) { delay(100) }; result(it) }
        vm.onInputChange("A"); vm.search(); runCurrent()
        vm.onInputChange("#반 전 #몰입감 #반전"); vm.search()
        advanceUntilIdle()
        assertEquals(1, calls)
        assertEquals(listOf("반전", "몰입감"), vm.uiState.value.keywords)
        assertTrue(vm.uiState.value.results.isEmpty())
        assertEquals(SearchResultState.Unavailable, vm.uiState.value.result)
        vm.removeKeyword("몰입감")
        assertEquals(listOf("반전"), vm.uiState.value.keywords)
        vm.onInputChange("새 제목")
        assertEquals(SearchResultState.Idle, vm.uiState.value.result)
        assertTrue(vm.uiState.value.results.isEmpty())
    }

    @Test fun editingOrClearingInvalidatesPendingRequest() = runTest(dispatcher) {
        val vm = model { withContext(NonCancellable) { delay(100) }; result(it) }
        vm.onInputChange("A"); vm.search(); runCurrent()
        vm.onInputChange("")
        advanceUntilIdle()
        assertEquals(SearchResultState.Idle, vm.uiState.value.result)
        assertTrue(vm.uiState.value.results.isEmpty())
    }

    @Test fun failureKeepsInputHidesExceptionDetailsAndCanRetry() = runTest(dispatcher) {
        var fail = true
        val vm = model { if (fail) error("SECRET-TOKEN"); result(it) }
        vm.onInputChange("검색"); vm.search(); runCurrent()
        assertEquals(SearchResultState.Error, vm.uiState.value.result)
        assertEquals("검색", vm.uiState.value.input)
        assertFalse(vm.uiState.value.errorMessage!!.contains("SECRET-TOKEN"))
        fail = false; vm.search(); runCurrent()
        assertEquals(SearchResultState.Content, vm.uiState.value.result)
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test fun emptyResponseAndMissingTokenHaveDistinctStates() = runTest(dispatcher) {
        val empty = model { TmdbSearchResponse(emptyList()) }
        empty.onInputChange("없음"); empty.search(); runCurrent()
        assertEquals(SearchResultState.Empty, empty.uiState.value.result)
        val missing = model { throw MissingTmdbTokenException() }
        missing.onInputChange("제목"); missing.search(); runCurrent()
        assertEquals(SearchResultState.Error, missing.uiState.value.result)
        assertTrue(missing.uiState.value.errorMessage!!.contains("인증 토큰"))
    }

    @Test fun newViewModelStartsEmptyAndIdleWithoutCallingApi() = runTest(dispatcher) {
        var apiCalls = 0

        val vm = model {
            apiCalls++
            result(it)
        }

        advanceUntilIdle()

        assertEquals("", vm.uiState.value.input)
        assertEquals(SearchResultState.Idle, vm.uiState.value.result)
        assertTrue(vm.uiState.value.results.isEmpty())
        assertEquals(0, apiCalls)
    }
}
