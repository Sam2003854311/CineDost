package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AdminRecord
import com.example.data.model.CuratedCollection
import com.example.data.model.Episode
import com.example.data.model.MediaTitle
import com.example.data.model.MediaType
import com.example.data.model.PublishStatus
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistItem
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class SampleStreamPreset(
    val label: String,
    val url: String,
)

object StarterCatalogPresets {
    val sampleStreams = listOf(
        SampleStreamPreset(
            label = "Tears of Steel (Sci-Fi HD MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
        ),
        SampleStreamPreset(
            label = "Sintel (Fantasy Action HD MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
        ),
        SampleStreamPreset(
            label = "Big Buck Bunny (Animation HD MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
        ),
        SampleStreamPreset(
            label = "Elephants Dream (Surreal Drama HD MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
        ),
        SampleStreamPreset(
            label = "For Bigger Blazes (Action Trailer MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
        ),
        SampleStreamPreset(
            label = "For Bigger Escapes (Thriller Trailer MP4)",
            url = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
        ),
    )
}

class CatalogRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> safeSnapshotFlow(
        path: String,
        operationType: OperationType,
        flowFactory: (uid: String) -> Flow<T>,
    ): Flow<T> = flow {
        val uid = requireUserId()
        emitAll(
            flowFactory(uid).catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val exceptionToLog = firestoreError ?: (error as? Exception)
                if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(exceptionToLog, operationType, path)
                }
                throw error
            }
        )
    }

    fun observePublishedTitles(): Flow<List<MediaTitle>> =
        safeSnapshotFlow("titles", OperationType.LIST) {
            db.collection("titles")
                .whereEqualTo("status", PublishStatus.PUBLISHED.wireValue)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MediaTitle::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.featured }
                }
        }

    fun observeAllTitlesAdmin(): Flow<List<MediaTitle>> =
        safeSnapshotFlow("titles", OperationType.LIST) {
            db.collection("titles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MediaTitle::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
        }

    fun observeEpisodes(titleId: String, isAdmin: Boolean): Flow<List<Episode>> =
        safeSnapshotFlow("titles/$titleId/episodes", OperationType.LIST) {
            val baseRef = db.collection("titles").document(titleId).collection("episodes")
            val query = if (isAdmin) {
                baseRef
            } else {
                baseRef.whereEqualTo("status", PublishStatus.PUBLISHED.wireValue)
            }
            query.snapshots().map { snapshot ->
                snapshot.toObjects(
                    Episode::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedWith(compareBy<Episode> { it.seasonNumber }.thenBy { it.episodeNumber })
            }
        }

    fun observeActiveCollections(): Flow<List<CuratedCollection>> =
        safeSnapshotFlow("curated_collections", OperationType.LIST) {
            db.collection("curated_collections")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CuratedCollection::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
        }

    fun observeAllCollectionsAdmin(): Flow<List<CuratedCollection>> =
        safeSnapshotFlow("curated_collections", OperationType.LIST) {
            db.collection("curated_collections")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CuratedCollection::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
        }

    fun observeWatchlist(userId: String): Flow<List<WatchlistItem>> =
        safeSnapshotFlow("users/$userId/watchlist", OperationType.LIST) { uid ->
            check(uid == userId) { "Signed-in user changed." }
            db.collection("users").document(userId).collection("watchlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        }

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryEntry>> =
        safeSnapshotFlow("users/$userId/watch_history", OperationType.LIST) { uid ->
            check(uid == userId) { "Signed-in user changed." }
            db.collection("users").document(userId).collection("watch_history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchHistoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
        }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        safeSnapshotFlow("users/$userId", OperationType.GET) { uid ->
            check(uid == userId) { "Signed-in user changed." }
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
        }

    fun observeAdminDocExists(userId: String): Flow<Boolean> =
        safeSnapshotFlow("admins/$userId", OperationType.GET) { uid ->
            check(uid == userId) { "Signed-in user changed." }
            db.collection("admins").document(userId)
                .snapshots()
                .map { it.exists() }
        }

    fun observeAdminsList(): Flow<List<AdminRecord>> =
        safeSnapshotFlow("admins", OperationType.LIST) {
            db.collection("admins")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
        }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        photoUrl: String?,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.ifBlank { "CinePulse Member" }.take(80)
            if (!snap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (!photoUrl.isNullOrBlank()) {
                        put("photoUrl", photoUrl.take(600))
                    }
                    put("preferredLanguage", "All")
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updatePayload = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (!photoUrl.isNullOrBlank()) {
                        put("photoUrl", photoUrl.take(600))
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(userId: String, language: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to language.trim().ifBlank { "All" }.take(30),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleWatchlist(userId: String, titleId: String, currentlyInList: Boolean): Result<Unit> {
        val path = "users/$userId/watchlist/$titleId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(titleId.isNotBlank()) { "Title ID must not be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("watchlist").document(titleId)
            if (currentlyInList) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "titleId" to titleId,
                        "addedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWatchProgress(
        userId: String,
        titleId: String,
        episodeId: String,
        positionMs: Long,
        durationMs: Long,
    ): Result<Unit> {
        val path = "users/$userId/watch_history/$titleId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(titleId.isNotBlank()) { "Title ID must not be blank." }
            val docRef = db.collection("users").document(uid)
                .collection("watch_history").document(titleId)
            val safePos = positionMs.coerceAtLeast(0L)
            val safeDur = durationMs.coerceAtLeast(0L)
            val completed = safeDur > 0L && safePos >= (safeDur * 0.92).toLong()
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "titleId" to titleId,
                        "episodeId" to episodeId.take(128),
                        "positionMs" to safePos,
                        "durationMs" to safeDur,
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "episodeId" to episodeId.take(128),
                        "positionMs" to safePos,
                        "durationMs" to safeDur,
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN CATALOG MUTATIONS ---

    suspend fun saveTitle(title: MediaTitle): Result<String> {
        var path = "titles/${title.id.ifBlank { "new" }}"
        return try {
            val uid = requireUserId()
            require(title.title.isNotBlank()) { "Title cannot be blank." }
            require(title.synopsis.isNotBlank()) { "Synopsis cannot be blank." }
            val collection = db.collection("titles")
            if (title.id.isBlank()) {
                val docRef = collection.document()
                path = docRef.path
                docRef.set(title.toCreateMap(uid)).await()
                Result.success(docRef.id)
            } else {
                val docRef = collection.document(title.id)
                path = docRef.path
                docRef.update(title.toUpdateMap()).await()
                Result.success(title.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTitleFeatured(title: MediaTitle): Result<Unit> {
        val path = "titles/${title.id}"
        return try {
            requireUserId()
            require(title.id.isNotBlank())
            db.collection("titles").document(title.id).update(
                mapOf(
                    "featured" to !title.featured,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTitleStatus(title: MediaTitle): Result<Unit> {
        val path = "titles/${title.id}"
        return try {
            requireUserId()
            require(title.id.isNotBlank())
            val nextStatus = if (title.isPublished) PublishStatus.DRAFT.wireValue else PublishStatus.PUBLISHED.wireValue
            db.collection("titles").document(title.id).update(
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleTitleVip(title: MediaTitle): Result<Unit> {
        val path = "titles/${title.id}"
        return try {
            requireUserId()
            require(title.id.isNotBlank())
            db.collection("titles").document(title.id).update(
                mapOf(
                    "vipRequired" to !title.vipRequired,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTitle(titleId: String): Result<Unit> {
        val path = "titles/$titleId"
        return try {
            requireUserId()
            require(titleId.isNotBlank())
            val episodesSnap = db.collection("titles").document(titleId).collection("episodes").get().await()
            val batch = db.batch()
            episodesSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("titles").document(titleId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveEpisode(titleId: String, episode: Episode): Result<String> {
        var path = "titles/$titleId/episodes/${episode.id.ifBlank { "new" }}"
        return try {
            val uid = requireUserId()
            require(titleId.isNotBlank())
            require(episode.episodeTitle.isNotBlank()) { "Episode title is required." }
            require(episode.streamUrl.isNotBlank()) { "Episode stream URL is required." }
            val colRef = db.collection("titles").document(titleId).collection("episodes")
            if (episode.id.isBlank()) {
                val docRef = colRef.document()
                path = docRef.path
                docRef.set(episode.toCreateMap(uid)).await()
                Result.success(docRef.id)
            } else {
                val docRef = colRef.document(episode.id)
                path = docRef.path
                docRef.update(episode.toUpdateMap()).await()
                Result.success(episode.id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEpisode(titleId: String, episodeId: String): Result<Unit> {
        val path = "titles/$titleId/episodes/$episodeId"
        return try {
            requireUserId()
            db.collection("titles").document(titleId).collection("episodes").document(episodeId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCuratedCollection(collection: CuratedCollection): Result<Unit> {
        var path = "curated_collections/${collection.id.ifBlank { "new" }}"
        return try {
            val uid = requireUserId()
            require(collection.name.isNotBlank()) { "Collection name is required." }
            val colRef = db.collection("curated_collections")
            if (collection.id.isBlank()) {
                val docRef = colRef.document()
                path = docRef.path
                docRef.set(collection.toCreateMap(uid)).await()
            } else {
                val docRef = colRef.document(collection.id)
                path = docRef.path
                docRef.update(collection.toUpdateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCuratedCollection(collectionId: String): Result<Unit> {
        val path = "curated_collections/$collectionId"
        return try {
            requireUserId()
            db.collection("curated_collections").document(collectionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun grantAdminAccess(targetUid: String, note: String): Result<Unit> {
        val cleanUid = targetUid.trim()
        val path = "admins/$cleanUid"
        return try {
            val uid = requireUserId()
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{1,128}$"))) {
                "Enter a valid alphanumeric Firebase UID."
            }
            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "adminUid" to cleanUid,
                    "note" to note.trim().take(120),
                    "grantedBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeAdminAccess(targetUid: String): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            requireUserId()
            db.collection("admins").document(targetUid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCatalog(): Result<Unit> {
        val path = "titles"
        return try {
            val uid = requireUserId()
            val batch = db.batch()

            val starterTitles = listOf(
                "title_orbital_rift" to MediaTitle(
                    title = "Orbital Rift: Horizon",
                    synopsis = "When a deep-space relay detects an impossible singularity above Europa, Commander Rhea Vance leads a daring solo descent across the luminous cosmic veil.",
                    mediaType = MediaType.MOVIE.wireValue,
                    genre = "Sci-Fi",
                    language = "English",
                    releaseYear = 2026L,
                    durationMinutes = 138L,
                    ageRating = "U/A 13+",
                    ratingScore = 9.1,
                    vipRequired = true,
                    featured = true,
                    status = PublishStatus.PUBLISHED.wireValue,
                    streamUrl = StarterCatalogPresets.sampleStreams[0].url,
                    localArtworkKey = "scifi",
                    castList = listOf("Ananya Rao", "Vikramaditya Sen", "Elena Rostova"),
                ),
                "title_neon_rain" to MediaTitle(
                    title = "Neon Rain: Sector 9",
                    synopsis = "In a rain-drenched megacity wired with neural surveillance, a suspended cyber-crime inspector uncovers a phantom syndicate rewriting citizens' memories.",
                    mediaType = MediaType.SERIES.wireValue,
                    genre = "Thriller",
                    language = "Hindi",
                    releaseYear = 2026L,
                    durationMinutes = 48L,
                    ageRating = "U/A 16+",
                    ratingScore = 8.9,
                    vipRequired = true,
                    featured = true,
                    status = PublishStatus.PUBLISHED.wireValue,
                    streamUrl = StarterCatalogPresets.sampleStreams[1].url,
                    localArtworkKey = "thriller",
                    castList = listOf("Kabir Malhotra", "Zoya Akhtar", "Arjun Dev"),
                ),
                "title_canyon_strike" to MediaTitle(
                    title = "Mirage Extraction",
                    synopsis = "A black-ops aviation crew has ninety minutes before sunset to recover an encrypted satellite core from a fortified desert canyon.",
                    mediaType = MediaType.MOVIE.wireValue,
                    genre = "Action",
                    language = "Hindi",
                    releaseYear = 2025L,
                    durationMinutes = 126L,
                    ageRating = "U/A 16+",
                    ratingScore = 8.6,
                    vipRequired = false,
                    featured = true,
                    status = PublishStatus.PUBLISHED.wireValue,
                    streamUrl = StarterCatalogPresets.sampleStreams[4].url,
                    localArtworkKey = "action",
                    castList = listOf("Rohan Kapoor", "Meera Nair", "Devansh Joshi"),
                ),
                "title_emerald_forest" to MediaTitle(
                    title = "Forest Guardians",
                    synopsis = "A spirited woodland hero bands together with unlikely forest companions for an unforgettable animated adventure filled with humor and heart.",
                    mediaType = MediaType.MOVIE.wireValue,
                    genre = "Animation",
                    language = "English",
                    releaseYear = 2025L,
                    durationMinutes = 94L,
                    ageRating = "U",
                    ratingScore = 8.8,
                    vipRequired = false,
                    featured = false,
                    status = PublishStatus.PUBLISHED.wireValue,
                    streamUrl = StarterCatalogPresets.sampleStreams[2].url,
                    localArtworkKey = "hero",
                    castList = listOf("Sacha Ton", "Aria Menon"),
                ),
                "title_glass_protocol" to MediaTitle(
                    title = "The Glass Protocol",
                    synopsis = "Two rival cryptography engineers race through Tokyo and Mumbai after discovering a zero-day flaw inside global banking satellites.",
                    mediaType = MediaType.SERIES.wireValue,
                    genre = "Thriller",
                    language = "Tamil",
                    releaseYear = 2026L,
                    durationMinutes = 44L,
                    ageRating = "U/A 16+",
                    ratingScore = 8.7,
                    vipRequired = true,
                    featured = false,
                    status = PublishStatus.PUBLISHED.wireValue,
                    streamUrl = StarterCatalogPresets.sampleStreams[5].url,
                    localArtworkKey = "thriller",
                    castList = listOf("Karthik Surya", "Nitya Menon", "Prakash Raj"),
                ),
                "title_dream_machina" to MediaTitle(
                    title = "Clockwork Reverie",
                    synopsis = "Inside an endless mechanical archive, an apprentice archivist confronts the memories embedded inside living clockwork machines.",
                    mediaType = MediaType.MOVIE.wireValue,
                    genre = "Drama",
                    language = "Malayalam",
                    releaseYear = 2025L,
                    durationMinutes = 108L,
                    ageRating = "U/A 13+",
                    ratingScore = 8.5,
                    vipRequired = false,
                    featured = false,
                    status = PublishStatus.PUBLISHED.wireValue,
                    streamUrl = StarterCatalogPresets.sampleStreams[3].url,
                    localArtworkKey = "scifi",
                    castList = listOf("Fahad V", "Nimisha S"),
                ),
            )

            starterTitles.forEach { (docId, item) ->
                val ref = db.collection("titles").document(docId)
                batch.set(ref, item.toCreateMap(uid))
            }

            // Seed episodes for Neon Rain & The Glass Protocol
            val episodes = listOf(
                Triple("title_neon_rain", "ep_s1_e1", Episode(
                    seasonNumber = 1L,
                    episodeNumber = 1L,
                    episodeTitle = "Phantom Signal",
                    synopsis = "An encrypted memory shard surfaces in Sector 9 during a citywide blackout.",
                    durationMinutes = 48L,
                    streamUrl = StarterCatalogPresets.sampleStreams[1].url,
                    status = PublishStatus.PUBLISHED.wireValue,
                )),
                Triple("title_neon_rain", "ep_s1_e2", Episode(
                    seasonNumber = 1L,
                    episodeNumber = 2L,
                    episodeTitle = "Ghost in the Ledger",
                    synopsis = "Inspector Kabir traces the neural imprint back to an abandoned orbital lab.",
                    durationMinutes = 46L,
                    streamUrl = StarterCatalogPresets.sampleStreams[0].url,
                    status = PublishStatus.PUBLISHED.wireValue,
                )),
                Triple("title_glass_protocol", "ep_s1_e1", Episode(
                    seasonNumber = 1L,
                    episodeNumber = 1L,
                    episodeTitle = "Zero-Day Dawn",
                    synopsis = "A routine satellite handshake reveals a silent backdoor across three continents.",
                    durationMinutes = 44L,
                    streamUrl = StarterCatalogPresets.sampleStreams[5].url,
                    status = PublishStatus.PUBLISHED.wireValue,
                )),
            )

            episodes.forEach { (titleId, epId, ep) ->
                val epRef = db.collection("titles").document(titleId).collection("episodes").document(epId)
                batch.set(epRef, ep.toCreateMap(uid))
            }

            // Seed curated home collections
            val collections = listOf(
                "col_trending_originals" to CuratedCollection(
                    name = "CinePulse Originals",
                    subtitle = "Signature premieres & high-octane blockbusters",
                    genreFilter = "",
                    sortOrder = 1L,
                    active = true,
                ),
                "col_scifi_action" to CuratedCollection(
                    name = "Sci-Fi & High-Stakes Action",
                    subtitle = "Adrenaline, cosmic voyages, and tactical thrillers",
                    genreFilter = "Sci-Fi",
                    sortOrder = 2L,
                    active = true,
                ),
                "col_thriller_nights" to CuratedCollection(
                    name = "Midnight Thrillers",
                    subtitle = "Edge-of-your-seat mysteries & crime dramas",
                    genreFilter = "Thriller",
                    sortOrder = 3L,
                    active = true,
                ),
            )

            collections.forEach { (colId, col) ->
                val ref = db.collection("curated_collections").document(colId)
                batch.set(ref, col.toCreateMap(uid))
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
