package com.nohyam.hashtag.data.model

data class WorkDetail(
    val id: Int,
    val mediaType: MediaType,
    val title: String,
    val overview: String?,
    val year: Int?,
    val posterPath: String?
)

/** Only TMDB image paths are accepted; no credentials or arbitrary URL hosts. */
internal fun tmdbPosterUrl(path: String?): String? = path
    ?.takeIf { Regex("^/[A-Za-z0-9._-]+$").matches(it) }
    ?.let { "https://image.tmdb.org/t/p/w500$it" }
