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

class TmdbApiTest {
    private fun api(server: MockWebServer, token: String = "fake-test-token"): TmdbApi =
        Retrofit.Builder().baseUrl(server.url("/3/"))
            .client(NetworkModule.createClient(token))
            .addConverterFactory(GsonConverterFactory.create()).build().create(TmdbApi::class.java)

    @Test fun sendsExpectedRequestAndParsesMovieAndTv() = runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("""{"results":[{"id":1,"media_type":"movie","title":"영화","release_date":"2024-01-01","poster_path":"/poster.jpg"},{"id":1,"media_type":"tv","name":"드라마","first_air_date":"2023-01-01"}]}"""))
            val response = api(server).search("시간 여행")
            val request = server.takeRequest()
            assertEquals("/3/search/multi", request.requestUrl!!.encodedPath)
            assertEquals("시간 여행", request.requestUrl!!.queryParameter("query"))
            assertEquals("ko-KR", request.requestUrl!!.queryParameter("language"))
            assertEquals("false", request.requestUrl!!.queryParameter("include_adult"))
            assertEquals("1", request.requestUrl!!.queryParameter("page"))
            assertEquals("Bearer fake-test-token", request.getHeader("Authorization"))
            assertEquals("2023-01-01", response.results!![1]!!.firstAirDate)
            assertEquals("/poster.jpg", response.results!![0]!!.posterPath)
        }
    }

    @Test fun missingTokenDoesNotSendRequest() = runTest {
        MockWebServer().use { server ->
            try { api(server, "").search("제목"); fail("Expected missing token") }
            catch (_: MissingTmdbTokenException) { }
            assertEquals(0, server.requestCount)
        }
    }

    @Test fun httpErrorsAreNotSuccessfulEmptyResults() = runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(401).setBody("{}"))
            try { api(server).search("제목"); fail("Expected HTTP error") }
            catch (error: HttpException) { assertEquals(401, error.code()) }
        }
    }

    @Test fun malformedJsonFails() = runTest {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setBody("{\"results\":"))
            val failure = runCatching { api(server).search("제목") }.exceptionOrNull()
            assertNotNull(failure)
        }
    }
}
