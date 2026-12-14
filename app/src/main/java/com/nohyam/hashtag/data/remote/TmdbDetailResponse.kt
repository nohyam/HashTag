package com.nohyam.hashtag.data.remote

import com.google.gson.annotations.SerializedName

data class MovieDetailDto(
    val id: Int? = null,
    val title: String? = null,
    val overview: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null
)

data class TvDetailDto(
    val id: Int? = null,
    val name: String? = null,
    val overview: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null
)
