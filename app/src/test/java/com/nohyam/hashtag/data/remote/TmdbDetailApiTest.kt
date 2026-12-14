package com.nohyam.hashtag.data.remote

import com.nohyam.hashtag.di.NetworkModule
import com.nohyam.hashtag.di.MissingTmdbTokenException
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class TmdbDetailApiTest {
    private fun api(server: MockWebServer, token: String = "test-token") = Retrofit.Builder()
        .baseUrl(server.url("/3/"))
        .client(NetworkModule.createClient(token))
        .addConverterFactory(GsonConverterFactory.create()).build().create(TmdbDetailApi::class.java)

    @Test fun movieAndTvUseCorrectPathsLanguageAndDtoFields() = runTest {
        MockWebServer().use { server ->
            val api = api(server)
            server.enqueue(MockResponse().setBody("""{"id":7,"title":"영화","overview":"내용","release_date":"2024-01-01","poster_path":"/m.jpg"}"""))
            val movie = api.movie(7)
            val movieRequest = server.takeRequest()
            assertEquals("/3/movie/7?language=ko-KR", movieRequest.path)
            assertEquals("Bearer test-token", movieRequest.getHeader("Authorization"))
            assertEquals("영화", movie.title); assertEquals("/m.jpg", movie.posterPath)
            assertEquals("2024-01-01", movie.releaseDate)
            server.enqueue(MockResponse().setBody("""{"id":7,"name":"드라마","first_air_date":"2023-01-01"}"""))
            val tv = api.tv(7)
            assertEquals("/3/tv/7?language=ko-KR", server.takeRequest().path)
            assertEquals("드라마", tv.name); assertEquals("2023-01-01", tv.firstAirDate)
            assertNull(tv.posterPath)
        }
    }

    @Test fun retains404AndServerErrorCodes() = runTest {
        MockWebServer().use { server ->
            val api = api(server)
            for (code in listOf(404, 500)) {
                server.enqueue(MockResponse().setResponseCode(code).setBody("{}"))
                val failure = runCatching { api.movie(7) }.exceptionOrNull()
                assertTrue(failure is HttpException)
                assertEquals(code, (failure as HttpException).code())
            }
        }
    }

    @Test fun malformedJsonIsAnError() = runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("{\"id\":"))
            assertTrue(runCatching { api(server).tv(7) }.isFailure)
        }
    }

    @Test fun missingTokenNeverSendsRequest() = runTest {
        MockWebServer().use { server ->
            assertTrue(runCatching { api(server, "").movie(7) }.exceptionOrNull() is MissingTmdbTokenException)
            assertEquals(0, server.requestCount)
        }
    }
}
