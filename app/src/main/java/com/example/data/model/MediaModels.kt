package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class MediaType(val wireValue: String, val label: String) {
    MOVIE("MOVIE", "Movie"),
    SERIES("SERIES", "Series");

    companion object {
        fun fromRaw(raw: String): MediaType =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: MOVIE
    }
}

enum class PublishStatus(val wireValue: String, val label: String) {
    PUBLISHED("published", "Published"),
    DRAFT("draft", "Draft");

    companion object {
        fun fromRaw(raw: String): PublishStatus =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class MediaTitle(
    @DocumentId val id: String = "",
    val title: String = "",
    val synopsis: String = "",
    val mediaType: String = MediaType.MOVIE.wireValue,
    val genre: String = "Action",
    val language: String = "English",
    val releaseYear: Long = 2026L,
    val durationMinutes: Long = 120L,
    val ageRating: String = "U/A 13+",
    val ratingScore: Double = 8.4,
    val vipRequired: Boolean = false,
    val featured: Boolean = false,
    val status: String = PublishStatus.PUBLISHED.wireValue,
    val posterUrl: String = "",
    val backdropUrl: String = "",
    val streamUrl: String = "",
    val localArtworkKey: String = "",
    val castList: List<String> = emptyList(),
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val parsedMediaType: MediaType
        get() = MediaType.fromRaw(mediaType)

    val parsedStatus: PublishStatus
        get() = PublishStatus.fromRaw(status)

    val isPublished: Boolean
        get() = parsedStatus == PublishStatus.PUBLISHED

    fun formattedDuration(): String {
        val mins = durationMinutes.coerceAtLeast(1L)
        val h = mins / 60L
        val m = mins % 60L
        return if (h > 0L) "${h}h ${m}m" else "${m}m"
    }

    @DrawableRes
    fun fallbackArtworkRes(): Int = when (localArtworkKey.lowercase()) {
        "scifi" -> R.drawable.img_poster_scifi_1797141363191
        "thriller" -> R.drawable.img_poster_thriller_1797141363892
        "action" -> R.drawable.img_poster_action_1797141363840
        "hero" -> R.drawable.img_auth_hero_1797141363940
        else -> when (genre.lowercase()) {
            "sci-fi", "fantasy", "documentary" -> R.drawable.img_poster_scifi_1797141363191
            "thriller", "mystery", "crime", "drama" -> R.drawable.img_poster_thriller_1797141363892
            else -> R.drawable.img_poster_action_1797141363840
        }
    }

    fun toCreateMap(adminUid: String): Map<String, Any> = buildMap {
        put("title", title.trim().take(120))
        put("synopsis", synopsis.trim().take(1500))
        put("mediaType", MediaType.fromRaw(mediaType).wireValue)
        put("genre", genre.trim().take(40))
        put("language", language.trim().take(30))
        put("releaseYear", releaseYear.coerceIn(1900L, 2100L))
        put("durationMinutes", durationMinutes.coerceIn(1L, 600L))
        put("ageRating", ageRating.trim().take(16))
        put("ratingScore", ratingScore.coerceIn(0.0, 10.0))
        put("vipRequired", vipRequired)
        put("featured", featured)
        put("status", PublishStatus.fromRaw(status).wireValue)
        put("posterUrl", posterUrl.trim().take(600))
        put("backdropUrl", backdropUrl.trim().take(600))
        put("streamUrl", streamUrl.trim().take(600))
        if (localArtworkKey.isNotBlank()) {
            put("localArtworkKey", localArtworkKey.trim().take(60))
        }
        put("castList", castList.map { it.trim() }.filter { it.isNotBlank() }.take(12))
        put("createdBy", adminUid)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("title", title.trim().take(120))
        put("synopsis", synopsis.trim().take(1500))
        put("mediaType", MediaType.fromRaw(mediaType).wireValue)
        put("genre", genre.trim().take(40))
        put("language", language.trim().take(30))
        put("releaseYear", releaseYear.coerceIn(1900L, 2100L))
        put("durationMinutes", durationMinutes.coerceIn(1L, 600L))
        put("ageRating", ageRating.trim().take(16))
        put("ratingScore", ratingScore.coerceIn(0.0, 10.0))
        put("vipRequired", vipRequired)
        put("featured", featured)
        put("status", PublishStatus.fromRaw(status).wireValue)
        put("posterUrl", posterUrl.trim().take(600))
        put("backdropUrl", backdropUrl.trim().take(600))
        put("streamUrl", streamUrl.trim().take(600))
        if (localArtworkKey.isNotBlank()) {
            put("localArtworkKey", localArtworkKey.trim().take(60))
        }
        put("castList", castList.map { it.trim() }.filter { it.isNotBlank() }.take(12))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Episode(
    @DocumentId val id: String = "",
    val seasonNumber: Long = 1L,
    val episodeNumber: Long = 1L,
    val episodeTitle: String = "",
    val synopsis: String = "",
    val durationMinutes: Long = 45L,
    val streamUrl: String = "",
    val thumbnailUrl: String = "",
    val status: String = PublishStatus.PUBLISHED.wireValue,
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(adminUid: String): Map<String, Any> = mapOf(
        "seasonNumber" to seasonNumber.coerceIn(1L, 50L),
        "episodeNumber" to episodeNumber.coerceIn(1L, 500L),
        "episodeTitle" to episodeTitle.trim().take(120),
        "synopsis" to synopsis.trim().take(1000),
        "durationMinutes" to durationMinutes.coerceIn(1L, 300L),
        "streamUrl" to streamUrl.trim().take(600),
        "thumbnailUrl" to thumbnailUrl.trim().take(600),
        "status" to PublishStatus.fromRaw(status).wireValue,
        "createdBy" to adminUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "seasonNumber" to seasonNumber.coerceIn(1L, 50L),
        "episodeNumber" to episodeNumber.coerceIn(1L, 500L),
        "episodeTitle" to episodeTitle.trim().take(120),
        "synopsis" to synopsis.trim().take(1000),
        "durationMinutes" to durationMinutes.coerceIn(1L, 300L),
        "streamUrl" to streamUrl.trim().take(600),
        "thumbnailUrl" to thumbnailUrl.trim().take(600),
        "status" to PublishStatus.fromRaw(status).wireValue,
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class CuratedCollection(
    @DocumentId val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val genreFilter: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    fun toCreateMap(adminUid: String): Map<String, Any> = mapOf(
        "name" to name.trim().take(80),
        "subtitle" to subtitle.trim().take(160),
        "genreFilter" to genreFilter.trim().take(40),
        "sortOrder" to sortOrder.coerceIn(0L, 100L),
        "active" to active,
        "createdBy" to adminUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "name" to name.trim().take(80),
        "subtitle" to subtitle.trim().take(160),
        "genreFilter" to genreFilter.trim().take(40),
        "sortOrder" to sortOrder.coerceIn(0L, 100L),
        "active" to active,
        "updatedAt" to FieldValue.serverTimestamp(),
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val preferredLanguage: String = "All",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchlistItem(
    @DocumentId val id: String = "",
    val titleId: String = "",
    val addedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryEntry(
    @DocumentId val id: String = "",
    val titleId: String = "",
    val episodeId: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    val updatedAt: Timestamp? = null,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

@Keep
@IgnoreExtraProperties
data class AdminRecord(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val note: String = "",
    val grantedBy: String = "",
    val createdAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
