package com.leonxlnx.imagesorter.ui.swipe

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.leonxlnx.imagesorter.ImageSorterApp
import com.leonxlnx.imagesorter.R
import com.leonxlnx.imagesorter.data.FolderRepository
import com.leonxlnx.imagesorter.data.Photo
import com.leonxlnx.imagesorter.data.PhotoRepository
import com.leonxlnx.imagesorter.data.ReviewedRepository
import com.leonxlnx.imagesorter.data.SettingsRepository
import com.leonxlnx.imagesorter.data.FolderRoot
import com.leonxlnx.imagesorter.data.SortAction
import com.leonxlnx.imagesorter.data.SortActions
import com.leonxlnx.imagesorter.data.SortFolder
import com.leonxlnx.imagesorter.data.SortResult
import com.leonxlnx.imagesorter.data.UndoToken
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Counters for the current session. Reset whenever the queue reloads. */
data class SessionStats(
    val deleted: Int = 0,
    val kept: Int = 0,
    val favorited: Int = 0,
    val moved: Int = 0,
) {
    val total: Int get() = deleted + kept + favorited + moved
}

data class SwipeUiState(
    val isLoading: Boolean = true,
    val queue: List<Photo> = emptyList(),
    val cursor: Int = 0,
    val showHints: Boolean = true,
    val showMetadata: Boolean = true,
    val reduceMotion: Boolean = false,
    val haptics: Boolean = true,
    val undo: UndoToken? = null,
    val folders: List<SortFolder> = emptyList(),
    val pendingDeleteCount: Int = 0,
    val batchSize: Int = 10,
    val dragThresholdDp: Int = 96,
    val stackDepth: Int = 2,
    val folderRoot: FolderRoot = FolderRoot.Pictures,
    val stats: SessionStats = SessionStats(),
) {
    val isEmpty: Boolean get() = queue.isEmpty() || cursor >= queue.size
    val currentPhoto: Photo? get() = queue.getOrNull(cursor)
    val nextPhoto: Photo? get() = queue.getOrNull(cursor + 1)
    val nextNextPhoto: Photo? get() = queue.getOrNull(cursor + 2)
    val totalProcessed: Int get() = cursor.coerceAtMost(queue.size)
}

sealed interface SwipeEvent {
    data class LaunchIntent(val intentSender: android.content.IntentSender) : SwipeEvent
    data class ChooseFolderForDown(val photoId: Long) : SwipeEvent
    data class Error(val message: String) : SwipeEvent
    data class Info(val message: String) : SwipeEvent
}

class SwipeViewModel(
    application: Application,
    private val photoRepo: PhotoRepository,
    private val settingsRepo: SettingsRepository,
    private val folderRepo: FolderRepository,
    private val reviewedRepo: ReviewedRepository,
    private val sortActions: SortActions,
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(SwipeUiState())
    val state: StateFlow<SwipeUiState> = _state.asStateFlow()

    private val _events = Channel<SwipeEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var lastSwipe: PendingUndo? = null
    private var confirming = false
    private var processing = false

    init {
        viewModelScope.launch {
            folderRepo.folders.collect { _state.value = _state.value.copy(folders = it) }
        }
        viewModelScope.launch {
            settingsRepo.showHints.collect { _state.value = _state.value.copy(showHints = it) }
        }
        viewModelScope.launch {
            settingsRepo.showMetadata.collect { _state.value = _state.value.copy(showMetadata = it) }
        }
        viewModelScope.launch {
            settingsRepo.batchSize.collect { _state.value = _state.value.copy(batchSize = it) }
        }
        viewModelScope.launch {
            settingsRepo.dragThresholdDp.collect { _state.value = _state.value.copy(dragThresholdDp = it) }
        }
        viewModelScope.launch {
            settingsRepo.stackDepth.collect {
                val cap = if (getApplication<ImageSorterApp>().lowMemoryDevice) 1 else 2
                _state.value = _state.value.copy(stackDepth = it.coerceAtMost(cap))
            }
        }
        viewModelScope.launch {
            settingsRepo.haptics.collect { _state.value = _state.value.copy(haptics = it) }
        }
        viewModelScope.launch {
            settingsRepo.folderRoot.collect { _state.value = _state.value.copy(folderRoot = it) }
        }
        viewModelScope.launch {
            settingsRepo.reduceMotion.collect { _state.value = _state.value.copy(reduceMotion = it) }
        }
        viewModelScope.launch { reload() }
    }

    fun reload() {
        if (confirming || processing) return
        lastSwipe = null
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, undo = null)
            val dateRange = settingsRepo.dateRange.first()
            val includeVideos = settingsRepo.includeVideos.first()
            val skipReviewed = settingsRepo.skipReviewed.first()
            val sortOrder = settingsRepo.sortOrder.first()
            val photos = try {
                val reviewed = if (skipReviewed) reviewedRepo.ids() else emptySet()
                photoRepo.load(
                    dateRange = dateRange,
                    includeVideos = includeVideos,
                    excludeIds = if (sortActions.pendingCount == 0) reviewed else reviewed + sortActions.pendingIds(),
                    sortOrder = sortOrder,
                )
            } catch (e: android.database.sqlite.SQLiteException) {
                _events.send(SwipeEvent.Error(getApplication<Application>().getString(R.string.progress_error)))
                emptyList()
            } catch (e: SecurityException) {
                _events.send(SwipeEvent.Error(getApplication<Application>().getString(R.string.media_error)))
                emptyList()
            }
            _state.value = _state.value.copy(
                isLoading = false,
                queue = photos,
                cursor = 0,
                pendingDeleteCount = sortActions.pendingCount,
                stats = SessionStats(),
            )
        }
    }

    fun onSwipe(photo: Photo, direction: SwipeDirection) {
        if (processing || confirming || _state.value.isLoading || photo != _state.value.currentPhoto) return
        when (direction) {
            SwipeDirection.Right -> execute(photo, SortAction.Keep(photo.id))
            SwipeDirection.Left -> execute(photo, SortAction.EnqueueDelete(photo.id, photo.uri))
            SwipeDirection.Up -> {
                val favFolder = _state.value.folders.firstOrNull { it.isFavorite }
                if (favFolder == null) {
                    viewModelScope.launch {
                        _events.send(SwipeEvent.Error(getApplication<Application>().getString(R.string.favorite_error)))
                    }
                    return
                }
                execute(
                    photo,
                    SortAction.CopyTo(
                        photoId = photo.id,
                        srcUri = photo.uri,
                        folder = favFolder,
                        root = _state.value.folderRoot,
                        displayName = photo.displayName,
                        mimeType = photo.mimeType,
                        isVideo = photo.isVideo,
                    ),
                )
            }
            SwipeDirection.Down -> {
                val default = _state.value.folders.firstOrNull { it.isDefaultDown }
                val nonFavorites = _state.value.folders.filter { !it.isFavorite }
                if (default != null && nonFavorites.size <= 1) {
                    moveToFolder(photo, default)
                } else {
                    viewModelScope.launch { _events.send(SwipeEvent.ChooseFolderForDown(photo.id)) }
                }
            }
        }
    }

    fun moveToFolder(photo: Photo, folder: SortFolder) {
        execute(
            photo,
            SortAction.MoveTo(
                photoId = photo.id,
                srcUri = photo.uri,
                folder = folder,
                root = _state.value.folderRoot,
                displayName = photo.displayName,
                mimeType = photo.mimeType,
                isVideo = photo.isVideo,
            ),
        )
    }

    fun cancelDownPick() {
        _state.value = _state.value.copy(undo = null)
    }

    /** Manually triggers the batch delete dialog for whatever is queued. */
    fun flushPendingDeletes() {
        if (confirming || processing || sortActions.pendingCount == 0) return
        confirming = true
        viewModelScope.launch {
            when (val result = sortActions.flushPendingDeletes()) {
                null -> _events.send(SwipeEvent.Info("Nothing to delete"))
                is SortResult.NeedsConfirmation -> {
                    _events.send(SwipeEvent.LaunchIntent(result.intentSender))
                    return@launch
                }
                is SortResult.Done -> {
                    _events.send(SwipeEvent.Info(result.undo.description))
                    _state.value = _state.value.copy(pendingDeleteCount = 0)
                }
                is SortResult.Failed -> _events.send(SwipeEvent.Error(result.message))
                is SortResult.CopiedPendingDelete -> Unit
            }
            confirming = false
        }
    }

    fun finishTrash(confirmed: Boolean) {
        confirming = false
        sortActions.clearPendingDeletes()
        lastSwipe = null
        _state.value = _state.value.copy(pendingDeleteCount = 0, undo = null)
        if (!confirmed) reload()
    }

    private fun execute(photo: Photo, action: SortAction) {
        if (processing || confirming || photo != _state.value.currentPhoto) return
        processing = true
        viewModelScope.launch {
            val result = try {
                sortActions.execute(action)
            } catch (e: android.database.sqlite.SQLiteException) {
                SortResult.Failed(getApplication<Application>().getString(R.string.progress_error))
            } finally {
                processing = false
            }
            when (result) {
                is SortResult.Done -> {
                    lastSwipe = PendingUndo(photo, action)
                    _state.value = _state.value.copy(
                        cursor = _state.value.cursor + 1,
                        undo = result.undo,
                        stats = bumpStats(_state.value.stats, action),
                    )
                }
                is SortResult.CopiedPendingDelete -> {
                    lastSwipe = PendingUndo(photo, action)
                    val newCount = sortActions.pendingCount
                    _state.value = _state.value.copy(
                        cursor = _state.value.cursor + 1,
                        undo = result.undo,
                        pendingDeleteCount = newCount,
                        stats = bumpStats(_state.value.stats, action),
                    )
                    // Auto-flush whenever we hit the batch threshold.
                    if (newCount >= _state.value.batchSize) flushPendingDeletes()
                }
                is SortResult.NeedsConfirmation -> {
                    _events.send(SwipeEvent.LaunchIntent(result.intentSender))
                }
                is SortResult.Failed -> _events.send(SwipeEvent.Error(result.message))
            }
        }
    }

    private fun bumpStats(stats: SessionStats, action: SortAction): SessionStats = when (action) {
        is SortAction.Keep -> stats.copy(kept = stats.kept + 1)
        is SortAction.EnqueueDelete -> stats.copy(deleted = stats.deleted + 1)
        is SortAction.CopyTo -> stats.copy(favorited = stats.favorited + 1)
        is SortAction.MoveTo -> stats.copy(moved = stats.moved + 1)
    }

    fun consumeUndo() {
        if (processing || confirming) return
        val pending = lastSwipe ?: return
        processing = true
        lastSwipe = null
        viewModelScope.launch {
            try {
                if (pending.action is SortAction.Keep || pending.action is SortAction.CopyTo) {
                    reviewedRepo.unmark(pending.photo.id)
                }
            } catch (e: android.database.sqlite.SQLiteException) {
                _events.send(SwipeEvent.Error(getApplication<Application>().getString(R.string.progress_error)))
                return@launch
            } finally {
                processing = false
            }
            sortActions.removePendingDelete(pending.photo.id)
            val insertAt = (_state.value.cursor - 1).coerceAtLeast(0)
            _state.value = _state.value.copy(
                cursor = insertAt,
                undo = null,
                pendingDeleteCount = sortActions.pendingCount,
                stats = unBumpStats(_state.value.stats, pending.action),
            )
        }
    }

    private fun unBumpStats(stats: SessionStats, action: SortAction): SessionStats = when (action) {
        is SortAction.Keep -> stats.copy(kept = (stats.kept - 1).coerceAtLeast(0))
        is SortAction.EnqueueDelete -> stats.copy(deleted = (stats.deleted - 1).coerceAtLeast(0))
        is SortAction.CopyTo -> stats.copy(favorited = (stats.favorited - 1).coerceAtLeast(0))
        is SortAction.MoveTo -> stats.copy(moved = (stats.moved - 1).coerceAtLeast(0))
    }

    fun dismissUndo() {
        _state.value = _state.value.copy(undo = null)
    }

    private data class PendingUndo(val photo: Photo, val action: SortAction)

    companion object {
        fun factory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(
                modelClass: Class<T>,
                extras: CreationExtras,
            ): T {
                val application = extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                    as ImageSorterApp
                return SwipeViewModel(
                    application,
                    application.photoRepository,
                    application.settingsRepository,
                    application.folderRepository,
                    application.reviewedRepository,
                    application.sortActions,
                ) as T
            }
        }
    }
}
