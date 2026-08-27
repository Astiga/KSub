package fm.ksub.domain.playqueue

import fm.ksub.domain.models.TrackItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Manages the play queue in shared multiplatform code.
 * Eliminates duplication between Android and iOS MediaPlayerController implementations.
 */
class PlayQueueManager {
    private val _queueState = MutableStateFlow(PlayQueueState())
    val queueState: StateFlow<PlayQueueState> = _queueState.asStateFlow()

    /**
     * Sets the entire queue and current track.
     * Used when playing a track (clears queue, sets new track).
     */
    fun setQueue(tracks: List<TrackItem>, currentTrackId: String) {
        val currentIndex = tracks.indexOfFirst { it.id == currentTrackId }
            .takeIf { it >= 0 } ?: 0

        _queueState.value = PlayQueueState(
            tracks = tracks,
            currentIndex = currentIndex
        )
    }

    /**
     * Adds a single track to the end of the queue.
     */
    fun addToQueue(track: TrackItem) {
        val currentState = _queueState.value
        _queueState.value = currentState.copy(
            tracks = currentState.tracks + track
        )
    }

    /**
     * Adds multiple tracks to the end of the queue.
     * Returns the number of tracks added.
     */
    fun addTracksToQueue(tracks: List<TrackItem>): Int {
        if (tracks.isEmpty()) return 0

        val currentState = _queueState.value
        _queueState.value = currentState.copy(
            tracks = currentState.tracks + tracks
        )
        return tracks.size
    }

    /**
     * Clears the queue and adds multiple tracks, then sets the first as current.
     * Returns the number of tracks added.
     */
    fun playNowWithTracks(tracks: List<TrackItem>): Int {
        if (tracks.isEmpty()) return 0

        _queueState.value = PlayQueueState(
            tracks = tracks,
            currentIndex = 0
        )
        return tracks.size
    }

    /**
     * Removes a track at the specified index from the queue.
     * Returns information about what was removed.
     */
    fun removeFromQueue(index: Int): RemovalResult? {
        val currentState = _queueState.value

        // Validate index
        if (index < 0 || index >= currentState.tracks.size) {
            return null
        }

        val wasCurrentTrack = index == currentState.currentIndex
        val newTracks = currentState.tracks.toMutableList().apply { removeAt(index) }

        // Calculate new current index
        val newCurrentIndex = when {
            newTracks.isEmpty() -> -1
            wasCurrentTrack -> currentState.currentIndex // Stay at same index (next track moves into position)
            index < currentState.currentIndex -> currentState.currentIndex - 1 // Removed track was before current
            else -> currentState.currentIndex // Removed track was after current, no change
        }

        _queueState.value = PlayQueueState(
            tracks = newTracks,
            currentIndex = newCurrentIndex
        )

        val newCurrentTrack = newTracks.getOrNull(newCurrentIndex)

        return RemovalResult(
            wasCurrentTrack = wasCurrentTrack,
            newCurrentTrack = newCurrentTrack
        )
    }

    /**
     * Reorders a track from one index to another.
     * Updates currentIndex appropriately to track the currently playing track.
     *
     * @param fromIndex The current index of the track to move
     * @param toIndex The target index where the track should be moved
     * @return true if reorder was successful, false if indices are invalid
     */
    fun reorderTrack(fromIndex: Int, toIndex: Int): Boolean {
        val currentState = _queueState.value

        // Validate indices
        if (fromIndex < 0 || fromIndex >= currentState.tracks.size ||
            toIndex < 0 || toIndex >= currentState.tracks.size ||
            fromIndex == toIndex) {
            return false
        }

        // Create mutable copy and perform reorder
        val newTracks = currentState.tracks.toMutableList()
        val movedTrack = newTracks.removeAt(fromIndex)
        newTracks.add(toIndex, movedTrack)

        // Calculate new currentIndex
        val oldCurrentIndex = currentState.currentIndex
        val newCurrentIndex = when {
            oldCurrentIndex == fromIndex -> toIndex // Moved track was current track
            fromIndex < oldCurrentIndex && toIndex >= oldCurrentIndex -> oldCurrentIndex - 1 // Track moved from before to after current
            fromIndex > oldCurrentIndex && toIndex <= oldCurrentIndex -> oldCurrentIndex + 1 // Track moved from after to before current
            else -> oldCurrentIndex // Current track unaffected
        }

        _queueState.value = PlayQueueState(
            tracks = newTracks,
            currentIndex = newCurrentIndex
        )

        return true
    }

    /**
     * Clears the queue and adds a single track, then sets it as current.
     */
    fun playNow(track: TrackItem) {
        _queueState.value = PlayQueueState(
            tracks = listOf(track),
            currentIndex = 0
        )
    }

    /**
     * Advances to the next track in the queue.
     * Returns the next track if available, null if at end.
     */
    fun moveToNext(): TrackItem? {
        val currentState = _queueState.value
        if (currentState.tracks.isEmpty()) return null

        val nextIndex = currentState.currentIndex + 1
        if (nextIndex >= currentState.tracks.size) return null

        _queueState.value = currentState.copy(currentIndex = nextIndex)
        return currentState.tracks[nextIndex]
    }

    /**
     * Moves to the previous track in the queue.
     * Returns the previous track if available, null if at start.
     */
    fun moveToPrevious(): TrackItem? {
        val currentState = _queueState.value
        if (currentState.tracks.isEmpty() || currentState.currentIndex <= 0) return null

        val previousIndex = currentState.currentIndex - 1
        _queueState.value = currentState.copy(currentIndex = previousIndex)
        return currentState.tracks[previousIndex]
    }

    /**
     * Jumps to a specific index in the queue.
     * Returns the track at that index if valid, null otherwise.
     */
    fun jumpToIndex(index: Int): TrackItem? {
        val currentState = _queueState.value

        // Validate index
        if (index < 0 || index >= currentState.tracks.size) {
            return null
        }

        // Update state with new index
        _queueState.value = currentState.copy(currentIndex = index)
        return currentState.tracks[index]
    }

    /**
     * Returns the current track, or null if queue is empty.
     */
    fun getCurrentTrack(): TrackItem? {
        val currentState = _queueState.value
        return currentState.tracks.getOrNull(currentState.currentIndex)
    }

    /**
     * Checks if there is a next track available.
     */
    fun hasNext(): Boolean {
        val currentState = _queueState.value
        return currentState.currentIndex + 1 < currentState.tracks.size
    }

    /**
     * Checks if there is a previous track available.
     */
    fun hasPrevious(): Boolean {
        val currentState = _queueState.value
        return currentState.currentIndex > 0 && currentState.tracks.isNotEmpty()
    }

    /**
     * Clears all tracks from the queue.
     * Returns the previous state for undo functionality.
     */
    fun clearQueue(): PlayQueueState {
        val previousState = _queueState.value
        _queueState.value = PlayQueueState(
            tracks = emptyList(),
            currentIndex = -1
        )
        return previousState
    }

    /**
     * Restores the queue to a previous state.
     * Used for undo functionality.
     */
    fun restoreQueue(previousState: PlayQueueState) {
        _queueState.value = previousState
    }
}

/**
 * Represents the state of the play queue.
 */
data class PlayQueueState(
    val tracks: List<TrackItem> = emptyList(),
    val currentIndex: Int = -1
)

/**
 * Result of removing a track from the queue.
 */
data class RemovalResult(
    val wasCurrentTrack: Boolean,
    val newCurrentTrack: TrackItem?
)
