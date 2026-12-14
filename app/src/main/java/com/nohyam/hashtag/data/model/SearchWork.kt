package com.nohyam.hashtag.data.model

enum class MediaType(val routeValue: String, val label: String) {
    MOVIE("movie", "영화"), TV("tv", "드라마")
}

data class SearchWork(
    val id: Int,
    val mediaType: MediaType,
    val title: String,
    val year: Int?,
    val posterPath: String? = null
) {
    val key: String get() = "${mediaType.routeValue}:$id"
}
