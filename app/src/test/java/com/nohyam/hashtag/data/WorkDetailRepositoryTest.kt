package com.nohyam.hashtag.data

import com.nohyam.hashtag.data.model.MediaType
import com.nohyam.hashtag.data.model.tmdbPosterUrl
import com.nohyam.hashtag.data.remote.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class WorkDetailRepositoryTest {
    private fun repository(movie: MovieDetailDto = MovieDetailDto(7), tv: TvDetailDto = TvDetailDto(7)) =
        WorkDetailRepository(object : TmdbDetailApi {
            override suspend fun movie(id: Int, language: String) = movie
            override suspend fun tv(id: Int, language: String) = tv
        })

    @Test fun mapsMovieAndTvWithSameIdIndependently() = runTest {
        val repo = repository(MovieDetailDto(7, "영화", "줄거리", "2024-02-29", "/movie.jpg"),
            TvDetailDto(7, "드라마", "TV 줄거리", "2023-01-01", "/tv.jpg"))
        val movie = repo.getDetail(MediaType.MOVIE, 7)
        val tv = repo.getDetail(MediaType.TV, 7)
        assertEquals(MediaType.MOVIE, movie.mediaType)
        assertEquals(MediaType.TV, tv.mediaType)
        assertEquals("영화", movie.title)
        assertEquals("드라마", tv.title)
        assertEquals(2024, movie.year)
        assertEquals(2023, tv.year)
        assertEquals("줄거리", movie.overview)
        assertEquals("/tv.jpg", tv.posterPath)
    }

    @Test fun missingOrInvalidOptionalFieldsRemainContentWithFallbacks() = runTest {
        val repo = repository(MovieDetailDto(7, " ", "", "bad", " "))
        val work = repo.getDetail(MediaType.MOVIE, 7)
        assertEquals("제목 정보 없음", work.title)
        assertNull(work.overview); assertNull(work.year); assertNull(work.posterPath)
        val tv = repo.getDetail(MediaType.TV, 7)
        assertNull(tv.year); assertNull(tv.posterPath)
    }

    @Test fun malformedIdentityIsNotAcceptedAsEmptyContent() = runTest {
        for (dto in listOf(MovieDetailDto(), MovieDetailDto(8))) {
            assertTrue(runCatching { repository(dto).getDetail(MediaType.MOVIE, 7) }.isFailure)
        }
        assertTrue(runCatching { repository().getDetail(MediaType.MOVIE, -1) }.isFailure)
    }

    @Test fun posterUrlAcceptsOnlyTmdbPathsAndHandlesMissingPoster() {
        assertEquals("https://image.tmdb.org/t/p/w500/poster.jpg", tmdbPosterUrl("/poster.jpg"))
        for (path in listOf(null, "", " ", "https://other.test/p.jpg", "//other.test/p.jpg", "/p.jpg?token=x")) {
            assertNull(tmdbPosterUrl(path))
        }
    }
}
