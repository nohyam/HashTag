package com.nohyam.hashtag.data

import com.nohyam.hashtag.data.model.MediaType
import com.nohyam.hashtag.data.model.SearchWork
import com.nohyam.hashtag.data.remote.TmdbApi
import java.time.LocalDate
import javax.inject.Inject

class SearchRepository @Inject constructor(private val api: TmdbApi) {
    suspend fun searchTitle(query: String): List<SearchWork> {
        val response = api.search(query.trim())
        // A missing results field is a malformed response, not a successful empty search.
        val items = requireNotNull(response.results)
        return items.mapNotNull { item ->
            item ?: return@mapNotNull null
            val type = when (item.mediaType) {
                "movie" -> MediaType.MOVIE
                "tv" -> MediaType.TV
                else -> return@mapNotNull null
            }
            val id = item.id?.takeIf { it > 0 } ?: return@mapNotNull null
            val title = if (type == MediaType.MOVIE) item.title else item.name
            val date = if (type == MediaType.MOVIE) item.releaseDate else item.firstAirDate
            SearchWork(id, type,
                title?.takeIf { it.isNotBlank() } ?: "제목 정보 없음",
                runCatching { LocalDate.parse(date).year }.getOrNull(),
                item.posterPath?.takeIf { it.isNotBlank() })
        }.distinctBy { it.key }
    }
}
