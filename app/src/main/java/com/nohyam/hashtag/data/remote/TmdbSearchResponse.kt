package com.nohyam.hashtag.data.remote

import com.google.gson.annotations.SerializedName

data class TmdbSearchResponse(val results: List<TmdbSearchItem?>? = null)

data class TmdbSearchItem(
    val id: Int? = null,
    @SerializedName("media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    @SerializedName("release_date") val releaseDate: String? = null,
    @SerializedName("first_air_date") val firstAirDate: String? = null,
    @SerializedName("poster_path") val posterPath: String? = null
)
