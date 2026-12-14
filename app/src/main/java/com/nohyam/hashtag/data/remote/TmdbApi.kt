package com.nohyam.hashtag.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface TmdbApi {
    @GET("search/multi")
    suspend fun search(
        @Query("query") query: String,
        @Query("language") language: String = "ko-KR",
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1
    ): TmdbSearchResponse
}
