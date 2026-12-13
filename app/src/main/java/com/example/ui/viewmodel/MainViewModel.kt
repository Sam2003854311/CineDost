package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminRecord
import com.example.data.model.CuratedCollection
import com.example.data.model.Episode
import com.example.data.model.MediaTitle
import com.example.data.model.MediaType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.WatchHistoryEntry
import com.example.data.model.WatchlistItem
import com.example.data.remote.CatalogRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: CatalogRepository,
    val currentUserId: String,
    val userDisplayName: String,
    val userEmail: String?,
    val isEmailVerified: Boolean,
    val userPhotoUrl: String?,
) : ViewModel() {

    private companion object {
        const val TAG = "CinePulseVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val BOOTSTRAP_ADMIN_EMAIL = "kamarar2003@gmail.com"
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    private val isBootstrappedAdmin: Boolean =
        isEmailVerified && userEmail.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)

    val isAdmin: StateFlow<Boolean> = repository.observeAdminDocExists(currentUserId)
        .map { docExists -> isBootstrappedAdmin || docExists }
        .catch { error ->
            if (error is CancellationException) throw error
            emit(isBootstrappedAdmin)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = isBootstrappedAdmin,
        )

    val publishedTitlesState: StateFlow<UiState<List<MediaTitle>>> =
        repository.observePublishedTitles().toUiStateFlow("catalog")

    val adminTitlesState: StateFlow<UiState<List<MediaTitle>>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllTitlesAdmin()
            else flowOf(emptyList())
        }
        .toUiStateFlow("admin catalog")

    val curatedCollectionsState: StateFlow<UiState<List<CuratedCollection>>> =
        repository.observeActiveCollections().toUiStateFlow("collections")

    val adminCollectionsState: StateFlow<UiState<List<CuratedCollection>>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllCollectionsAdmin()
            else flowOf(emptyList())
        }
        .toUiStateFlow("admin collections")

    val adminRecordsState: StateFlow<UiState<List<AdminRecord>>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAdminsList()
            else flowOf(emptyList())
        }
        .toUiStateFlow("admins")

    val watchlistState: StateFlow<UiState<List<WatchlistItem>>> =
        repository.observeWatchlist(currentUserId).toUiStateFlow("watchlist")

    val watchHistoryState: StateFlow<UiState<List<WatchHistoryEntry>>> =
        repository.observeWatchHistory(currentUserId).toUiStateFlow("watch history")

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow("profile")

    // Search & Home Filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedGenre = MutableStateFlow("All")
    val selectedGenre = _selectedGenre.asStateFlow()

    private val _selectedLanguage = MutableStateFlow("All")
    val selectedLanguage = _selectedLanguage.asStateFlow()

    private val _selectedMediaType = MutableStateFlow<MediaType?>(null)
    val selectedMediaType = _selectedMediaType.asStateFlow()

    private val _vipOnlyFilter = MutableStateFlow(false)
    val vipOnlyFilter = _vipOnlyFilter.asStateFlow()

    // Active detail title episodes
    private val _activeDetailTitleId = MutableStateFlow<String?>(null)

    val activeEpisodesState: StateFlow<UiState<List<Episode>>> =
        combine(_activeDetailTitleId, isAdmin) { titleId, admin -> titleId to admin }
            .flatMapLatest { (titleId, admin) ->
                if (titleId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeEpisodes(titleId, admin)
            }
            .toUiStateFlow("episodes")

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating = _isMutating.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                userId = currentUserId,
                displayName = userDisplayName,
                photoUrl = userPhotoUrl,
            )
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedGenre(genre: String) {
        _selectedGenre.value = genre
    }

    fun setSelectedLanguage(language: String) {
        _selectedLanguage.value = language
    }

    fun setSelectedMediaType(type: MediaType?) {
        _selectedMediaType.value = type
    }

    fun toggleVipFilter() {
        _vipOnlyFilter.value = !_vipOnlyFilter.value
    }

    fun loadEpisodesForTitle(titleId: String) {
        _activeDetailTitleId.value = titleId
    }

    fun updatePreferredLanguage(language: String) {
        viewModelScope.launch {
            _selectedLanguage.value = language
            val res = repository.updatePreferredLanguage(currentUserId, language)
            if (res.isSuccess) {
                _events.tryEmit("Preferred language set to $language")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.message ?: "Could not update language")
            }
        }
    }

    fun toggleWatchlist(titleId: String, currentlyInList: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleWatchlist(currentUserId, titleId, currentlyInList)
            if (res.isSuccess) {
                _events.tryEmit(if (currentlyInList) "Removed from Watchlist" else "Added to Watchlist")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.message ?: "Watchlist update failed")
            }
        }
    }

    fun saveWatchProgress(titleId: String, episodeId: String, positionMs: Long, durationMs: Long) {
        if (titleId.isBlank() || durationMs <= 0L) return
        viewModelScope.launch {
            repository.saveWatchProgress(currentUserId, titleId, episodeId, positionMs, durationMs)
        }
    }

    // --- ADMIN ACTIONS ---

    fun saveTitle(title: MediaTitle, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveTitle(title)
            _isMutating.value = false
            res.onSuccess { savedId ->
                _events.tryEmit(if (title.id.isBlank()) "Title published to catalog" else "Title updated")
                onSaved(savedId)
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to save title")
            }
        }
    }

    fun toggleTitleFeatured(title: MediaTitle) {
        viewModelScope.launch {
            val res = repository.toggleTitleFeatured(title)
            if (res.isFailure) _events.tryEmit(res.exceptionOrNull()?.message ?: "Update failed")
        }
    }

    fun toggleTitleStatus(title: MediaTitle) {
        viewModelScope.launch {
            val res = repository.toggleTitleStatus(title)
            if (res.isSuccess) {
                _events.tryEmit(if (title.isPublished) "Moved to Drafts" else "Published Live")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.message ?: "Status update failed")
            }
        }
    }

    fun toggleTitleVip(title: MediaTitle) {
        viewModelScope.launch {
            val res = repository.toggleTitleVip(title)
            if (res.isFailure) _events.tryEmit(res.exceptionOrNull()?.message ?: "VIP update failed")
        }
    }

    fun deleteTitle(titleId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.deleteTitle(titleId)
            _isMutating.value = false
            res.onSuccess {
                _events.tryEmit("Title deleted from catalog")
                onDeleted()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to delete title")
            }
        }
    }

    fun saveEpisode(titleId: String, episode: Episode, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveEpisode(titleId, episode)
            _isMutating.value = false
            res.onSuccess {
                _events.tryEmit("Episode saved")
                onSaved()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to save episode")
            }
        }
    }

    fun deleteEpisode(titleId: String, episodeId: String) {
        viewModelScope.launch {
            val res = repository.deleteEpisode(titleId, episodeId)
            if (res.isSuccess) _events.tryEmit("Episode deleted")
            else _events.tryEmit(res.exceptionOrNull()?.message ?: "Delete failed")
        }
    }

    fun saveCuratedCollection(collection: CuratedCollection, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.saveCuratedCollection(collection)
            _isMutating.value = false
            res.onSuccess {
                _events.tryEmit("Collection saved")
                onSaved()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to save collection")
            }
        }
    }

    fun deleteCuratedCollection(collectionId: String) {
        viewModelScope.launch {
            val res = repository.deleteCuratedCollection(collectionId)
            if (res.isSuccess) _events.tryEmit("Collection removed")
            else _events.tryEmit(res.exceptionOrNull()?.message ?: "Delete failed")
        }
    }

    fun grantAdminAccess(targetUid: String, note: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.grantAdminAccess(targetUid, note)
            _isMutating.value = false
            res.onSuccess {
                _events.tryEmit("Admin access granted")
                onSuccess()
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to grant admin access")
            }
        }
    }

    fun revokeAdminAccess(targetUid: String) {
        viewModelScope.launch {
            val res = repository.revokeAdminAccess(targetUid)
            if (res.isSuccess) _events.tryEmit("Admin access revoked")
            else _events.tryEmit(res.exceptionOrNull()?.message ?: "Revoke failed")
        }
    }

    fun seedStarterCatalog() {
        viewModelScope.launch {
            _isMutating.value = true
            val res = repository.seedStarterCatalog()
            _isMutating.value = false
            res.onSuccess {
                _events.tryEmit("Starter OTT catalog & collections published!")
            }.onFailure { err ->
                _events.tryEmit(err.message ?: "Failed to seed catalog")
            }
        }
    }
}
