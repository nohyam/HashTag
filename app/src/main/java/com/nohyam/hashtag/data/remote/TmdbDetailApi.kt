package com.nohyam.hashtag.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbDetailApi {
    @GET("movie/{id}")
    suspend fun movie(@Path("id") id: Int, @Query("language") language: String = "ko-KR"): MovieDetailDto

    @GET("tv/{id}")
    suspend fun tv(@Path("id") id: Int, @Query("language") language: String = "ko-KR"): TvDetailDto
}
