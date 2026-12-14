package com.nohyam.hashtag.ui.detail

import com.nohyam.hashtag.data.WorkDetailRepository
import com.nohyam.hashtag.data.model.MediaType
import com.nohyam.hashtag.data.remote.*
import com.nohyam.hashtag.di.MissingTmdbTokenException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.*
import retrofit2.HttpException
import retrofit2.Response
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setup() { Dispatchers.setMain(dispatcher) }
    @After fun teardown() { Dispatchers.resetMain() }
    private fun model(movie: suspend (Int) -> MovieDetailDto = { MovieDetailDto(it) },
        tv: suspend (Int) -> TvDetailDto = { TvDetailDto(it) }) =
        DetailViewModel(WorkDetailRepository(object : TmdbDetailApi {
            override suspend fun movie(id: Int, language: String) = movie(id)
            override suspend fun tv(id: Int, language: String) = tv(id)
        }))
    private fun http(code: Int) = HttpException(Response.error<Any>(code, "SECRET".toResponseBody()))

    @Test fun loadsOnceAndPreservesContentForSameWork() = runTest(dispatcher) {
        var calls = 0
        val vm = model(movie = { calls++; MovieDetailDto(it, "제목") })
        vm.load("movie", 7)
        assertEquals(DetailUiState.Loading, vm.uiState.value)
        vm.load("movie", 7); runCurrent()
        assertEquals("제목", (vm.uiState.value as DetailUiState.Content).work.title)
        vm.load("movie", 7); vm.retry(); runCurrent()
        assertEquals(1, calls)
    }

    @Test fun sameNumericIdUsesDistinctMediaType() = runTest(dispatcher) {
        val vm = model()
        vm.load("movie", 7); runCurrent()
        vm.load("tv", 7); runCurrent()
        assertEquals(MediaType.TV, (vm.uiState.value as DetailUiState.Content).work.mediaType)
    }

    @Test fun distinguishesNotFoundAndErrorsAndRetriesWithoutDuplicates() = runTest(dispatcher) {
        var attempts = 0
        val vm = model(movie = { attempts++; if (attempts == 1) throw http(500); MovieDetailDto(it) })
        vm.load("movie", 7); runCurrent()
        assertTrue(vm.uiState.value is DetailUiState.Error)
        assertFalse((vm.uiState.value as DetailUiState.Error).message.contains("SECRET"))
        vm.load("movie", 7); runCurrent(); assertEquals(1, attempts)
        vm.retry(); vm.retry(); runCurrent()
        assertEquals(2, attempts)
        assertTrue(vm.uiState.value is DetailUiState.Content)
        val missing = model(movie = { throw http(404) })
        missing.load("movie", 7); runCurrent()
        assertEquals(DetailUiState.NotFound, missing.uiState.value)
    }

    @Test fun lateUncancellableResponseCannotReplaceAnotherWork() = runTest(dispatcher) {
        var old: Continuation<MovieDetailDto>? = null
        val vm = model(movie = { suspendCoroutine { old = it } })
        vm.load("movie", 7); runCurrent()
        vm.load("tv", 7); runCurrent()
        old!!.resume(MovieDetailDto(7, "늦은 영화")); runCurrent()
        assertEquals(MediaType.TV, (vm.uiState.value as DetailUiState.Content).work.mediaType)
    }

    @Test fun invalidArgumentsDoNotRequestAndDoNotAllowRetry() = runTest(dispatcher) {
        val vm = model(movie = { error("Must not request") }, tv = { error("Must not request") })
        for ((type, id) in listOf("drama" to 7, "movie" to -1)) {
            vm.load(type, id); vm.retry(); runCurrent()
            assertFalse((vm.uiState.value as DetailUiState.Error).canRetry)
        }
    }

    @Test fun missingFieldsAreContentButMissingIdIsError() = runTest(dispatcher) {
        val vm = model()
        vm.load("movie", 7); runCurrent()
        val work = (vm.uiState.value as DetailUiState.Content).work
        assertNull(work.overview); assertNull(work.posterPath); assertNull(work.year)
        val malformed = model(movie = { MovieDetailDto() })
        malformed.load("movie", 7); runCurrent()
        assertTrue(malformed.uiState.value is DetailUiState.Error)
    }

    @Test fun authenticationFailuresDoNotExposeExceptionText() = runTest(dispatcher) {
        for (failure in listOf(MissingTmdbTokenException(), http(401), http(403))) {
            val vm = model(movie = { throw failure })
            vm.load("movie", 7); runCurrent()
            val state = vm.uiState.value as DetailUiState.Error
            assertFalse(state.canRetry)
            assertFalse(state.message.contains("SECRET"))
        }
    }
}
