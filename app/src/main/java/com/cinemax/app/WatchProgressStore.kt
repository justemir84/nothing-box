package com.cinemax.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateListOf
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Bir film veya tek bir bölüm için kaldığı yer bilgisi.
 * Dizi bölümleri "tv:<id>:S<sezon>:E<bölüm>" anahtarıyla ayrı ayrı tutulur.
 */
data class WatchProgress(
    val mediaType: String,
    val mediaId: Int,
    val title: String,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val season: Int? = null,
    val episode: Int? = null,
    val episodeTitle: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val updatedAt: Long = 0L
) {
    val key: String
        get() = if (mediaType == "tv" && season != null && episode != null) {
            "tv:$mediaId:S$season:E$episode"
        } else {
            "$mediaType:$mediaId"
        }

    /** Dizi/film bazında "İzlemeye Devam Et" gruplaması için anahtar. */
    val showKey: String get() = "$mediaType:$mediaId"

    val fraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val started: Boolean get() = durationMs > 0L && fraction > 0.001f
    val completed: Boolean get() = durationMs > 0L && fraction >= 0.95f

    val remainingMinutes: Long
        get() = ((durationMs - positionMs) / 60_000L).coerceAtLeast(0L)

    /** "İzlemeye Devam Et" satırlarında gösterilen kısa bilgi. */
    val continueLabel: String
        get() {
            val mins = remainingMinutes.coerceAtLeast(1L)
            return if (mediaType == "tv" && season != null && episode != null) {
                "S$season B$episode • $mins dk kaldı"
            } else {
                "$mins dk kaldı"
            }
        }

    fun toMovie(): TmdbMovie = TmdbMovie(
        id = mediaId,
        title = title.takeIf { mediaType == "movie" },
        name = title.takeIf { mediaType == "tv" },
        poster_path = posterPath,
        backdrop_path = backdropPath,
        media_type = mediaType
    )
}

/** Kalıcı izleme ilerlemesi (SharedPreferences + Gson). */
object WatchProgressStore {
    private const val PREFS = "cinemax_watch_progress"
    private const val KEY = "entries"

    private val gson = Gson()
    private var prefs: SharedPreferences? = null

    val entries = mutableStateListOf<WatchProgress>()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        load()
    }

    private fun load() {
        val json = prefs?.getString(KEY, null) ?: return
        try {
            val type = object : TypeToken<List<WatchProgress>>() {}.type
            val list: List<WatchProgress> = gson.fromJson(json, type) ?: emptyList()
            entries.clear()
            entries.addAll(list)
        } catch (_: Exception) {
        }
    }

    private fun save() {
        try {
            prefs?.edit()?.putString(KEY, gson.toJson(entries.toList()))?.apply()
        } catch (_: Exception) {
        }
    }

    fun record(
        mediaType: String,
        mediaId: Int,
        title: String,
        posterPath: String?,
        backdropPath: String?,
        season: Int?,
        episode: Int?,
        episodeTitle: String?,
        positionMs: Long,
        durationMs: Long
    ) {
        if (mediaId <= 0 || durationMs <= 0L) return

        val entry = WatchProgress(
            mediaType = mediaType,
            mediaId = mediaId,
            title = title,
            posterPath = posterPath,
            backdropPath = backdropPath,
            season = season,
            episode = episode,
            episodeTitle = episodeTitle,
            positionMs = positionMs.coerceIn(0L, durationMs),
            durationMs = durationMs,
            updatedAt = System.currentTimeMillis()
        )

        val index = entries.indexOfFirst { it.key == entry.key }
        if (index >= 0) {
            entries[index] = entry
        } else {
            entries.add(0, entry)
        }
        save()
    }

    fun find(
        mediaType: String,
        mediaId: Int,
        season: Int? = null,
        episode: Int? = null
    ): WatchProgress? = entries.firstOrNull {
        it.mediaType == mediaType &&
            it.mediaId == mediaId &&
            (season == null || it.season == season) &&
            (episode == null || it.episode == episode)
    }

    fun forEpisode(mediaId: Int, season: Int, episode: Int): WatchProgress? =
        entries.firstOrNull {
            it.mediaType == "tv" &&
                it.mediaId == mediaId &&
                it.season == season &&
                it.episode == episode
        }

    /**
     * Her dizi/film için en son kaldığı yeri döndürür.
     * Tamamlanmış içerikler listeye girmez.
     */
    fun continueWatching(): List<WatchProgress> =
        entries
            .filter { it.started }
            .groupBy { it.showKey }
            .mapNotNull { (_, list) ->
                list.filter { !it.completed }.maxByOrNull { it.updatedAt }
            }
            .sortedByDescending { it.updatedAt }
}
