package com.nohyam.hashtag.data

import com.nohyam.hashtag.data.model.MediaType
import com.nohyam.hashtag.data.model.WorkDetail
import com.nohyam.hashtag.data.remote.TmdbDetailApi
import java.time.LocalDate
import javax.inject.Inject

class WorkDetailRepository @Inject constructor(private val api: TmdbDetailApi) {
    suspend fun getDetail(type: MediaType, id: Int): WorkDetail {
        require(id > 0)
        return when (type) {
            MediaType.MOVIE -> api.movie(id).let {
                map(id, type, it.id, it.title, it.overview, it.releaseDate, it.posterPath)
            }
            MediaType.TV -> api.tv(id).let {
                map(id, type, it.id, it.name, it.overview, it.firstAirDate, it.posterPath)
            }
        }
    }

    private fun map(requestId: Int, type: MediaType, id: Int?, title: String?,
        overview: String?, date: String?, poster: String?): WorkDetail {
        require(id == requestId) { "Invalid detail response" }
        return WorkDetail(requestId, type, title?.takeIf { it.isNotBlank() } ?: "제목 정보 없음",
            overview?.takeIf { it.isNotBlank() },
            runCatching { LocalDate.parse(date).year }.getOrNull(),
            poster?.takeIf { it.isNotBlank() })
    }
}
