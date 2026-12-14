package com.nohyam.hashtag.data

import com.nohyam.hashtag.data.model.MediaType
import com.nohyam.hashtag.data.remote.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class SearchRepositoryTest {
    private fun repository(items: List<TmdbSearchItem?>?) = SearchRepository(object : TmdbApi {
        override suspend fun search(query: String, language: String, includeAdult: Boolean, page: Int) =
            TmdbSearchResponse(items)
    })

    @Test fun filtersMapsAndDeduplicatesByMediaType() = runTest {
        val movie = TmdbSearchItem(7, "movie", title = "영화", releaseDate = "2024-02-29", posterPath = "/movie.jpg")
        val results = repository(listOf(movie, movie,
            TmdbSearchItem(7, "tv", name = "TV", firstAirDate = "2023-01-01"),
            TmdbSearchItem(8, "person"), TmdbSearchItem(0, "movie"), null)).searchTitle("제목")
        assertEquals(2, results.size)
        assertEquals(listOf("영화", "TV"), results.map { it.title })
        assertEquals(listOf(2024, 2023), results.map { it.year })
        assertEquals(listOf(MediaType.MOVIE, MediaType.TV), results.map { it.mediaType })
        assertNotEquals(results[0].key, results[1].key)
        assertEquals("movie:7", results[0].key)
        assertEquals("tv:7", results[1].key)
        assertEquals("/movie.jpg", results[0].posterPath)
        assertNull(results[1].posterPath)
    }

    @Test fun toleratesMissingFieldsAndInvalidDates() = runTest {
        val results = repository(listOf(TmdbSearchItem(1, "movie", releaseDate = "2024-99-99"),
            TmdbSearchItem(2, "tv"))).searchTitle("제목")
        assertTrue(results.all { it.title == "제목 정보 없음" && it.year == null && it.posterPath == null })
    }

    @Test fun emptyResultsAreSuccessful() = runTest {
        assertTrue(repository(emptyList()).searchTitle("없음").isEmpty())
    }

    @Test fun missingResultsAreNotTreatedAsEmptySuccess() = runTest {
        try { repository(null).searchTitle("제목"); fail("Expected malformed response") }
        catch (_: IllegalArgumentException) { }
    }
}
