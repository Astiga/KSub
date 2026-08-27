package fm.ksub.domain.playqueue

import fm.ksub.domain.models.TrackItem
import kotlin.test.*

class PlayQueueManagerTest {
    private lateinit var playQueueManager: PlayQueueManager
    private lateinit var testTracks: List<TrackItem>

    @BeforeTest
    fun setup() {
        playQueueManager = PlayQueueManager()
        testTracks = listOf(
            TrackItem(id = "1", name = "Track 1", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "3:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "2", name = "Track 2", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "4:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "3", name = "Track 3", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "5:00",
                fileType = "mp3", album = "", publishDate = "")
        )
    }

    @Test
    fun `setQueue sets tracks and finds current index`() {
        playQueueManager.setQueue(testTracks, "2")

        val state = playQueueManager.queueState.value
        assertEquals(3, state.tracks.size)
        assertEquals(1, state.currentIndex)
        assertEquals("Track 2", state.tracks[state.currentIndex].name)
    }

    @Test
    fun `setQueue with invalid trackId defaults to index 0`() {
        playQueueManager.setQueue(testTracks, "invalid")

        assertEquals(0, playQueueManager.queueState.value.currentIndex)
    }

    @Test
    fun `addToQueue appends track to end`() {
        playQueueManager.setQueue(testTracks.take(2), "1")

        playQueueManager.addToQueue(testTracks[2])

        val state = playQueueManager.queueState.value
        assertEquals(3, state.tracks.size)
        assertEquals("Track 3", state.tracks[2].name)
        assertEquals(0, state.currentIndex) // Index unchanged
    }

    @Test
    fun `playNow clears queue and sets single track`() {
        playQueueManager.setQueue(testTracks, "2")

        playQueueManager.playNow(testTracks[0])

        val state = playQueueManager.queueState.value
        assertEquals(1, state.tracks.size)
        assertEquals(0, state.currentIndex)
        assertEquals("Track 1", state.tracks[0].name)
    }

    @Test
    fun `moveToNext advances index and returns track`() {
        playQueueManager.setQueue(testTracks, "1")

        val nextTrack = playQueueManager.moveToNext()

        assertNotNull(nextTrack)
        assertEquals("Track 2", nextTrack.name)
        assertEquals(1, playQueueManager.queueState.value.currentIndex)
    }

    @Test
    fun `moveToNext at end returns null`() {
        playQueueManager.setQueue(testTracks, "3")

        val nextTrack = playQueueManager.moveToNext()

        assertNull(nextTrack)
        assertEquals(2, playQueueManager.queueState.value.currentIndex) // Unchanged
    }

    @Test
    fun `moveToPrevious decrements index and returns track`() {
        playQueueManager.setQueue(testTracks, "2")

        val previousTrack = playQueueManager.moveToPrevious()

        assertNotNull(previousTrack)
        assertEquals("Track 1", previousTrack.name)
        assertEquals(0, playQueueManager.queueState.value.currentIndex)
    }

    @Test
    fun `moveToPrevious at start returns null`() {
        playQueueManager.setQueue(testTracks, "1")

        val previousTrack = playQueueManager.moveToPrevious()

        assertNull(previousTrack)
        assertEquals(0, playQueueManager.queueState.value.currentIndex) // Unchanged
    }

    @Test
    fun `jumpToIndex with valid index updates currentIndex and returns track`() {
        playQueueManager.setQueue(testTracks, "1")

        val result = playQueueManager.jumpToIndex(2)

        assertNotNull(result)
        assertEquals("3", result.id)
        assertEquals("Track 3", result.name)
        assertEquals(2, playQueueManager.queueState.value.currentIndex)
    }

    @Test
    fun `jumpToIndex with negative index returns null`() {
        playQueueManager.setQueue(testTracks, "1")

        val result = playQueueManager.jumpToIndex(-1)

        assertNull(result)
        assertEquals(0, playQueueManager.queueState.value.currentIndex) // Unchanged
    }

    @Test
    fun `jumpToIndex with out-of-bounds index returns null`() {
        playQueueManager.setQueue(testTracks, "1")

        val result = playQueueManager.jumpToIndex(5)

        assertNull(result)
        assertEquals(0, playQueueManager.queueState.value.currentIndex) // Unchanged
    }

    @Test
    fun `jumpToIndex with empty queue returns null`() {
        val result = playQueueManager.jumpToIndex(0)

        assertNull(result)
    }

    @Test
    fun `getCurrentTrack returns track at current index`() {
        playQueueManager.setQueue(testTracks, "2")

        val currentTrack = playQueueManager.getCurrentTrack()

        assertNotNull(currentTrack)
        assertEquals("Track 2", currentTrack.name)
    }

    @Test
    fun `getCurrentTrack returns null for empty queue`() {
        val currentTrack = playQueueManager.getCurrentTrack()

        assertNull(currentTrack)
    }

    @Test
    fun `hasNext returns true when not at end`() {
        playQueueManager.setQueue(testTracks, "1")

        assertTrue(playQueueManager.hasNext())
    }

    @Test
    fun `hasNext returns false at end`() {
        playQueueManager.setQueue(testTracks, "3")

        assertFalse(playQueueManager.hasNext())
    }

    @Test
    fun `hasPrevious returns true when not at start`() {
        playQueueManager.setQueue(testTracks, "2")

        assertTrue(playQueueManager.hasPrevious())
    }

    @Test
    fun `hasPrevious returns false at start`() {
        playQueueManager.setQueue(testTracks, "1")

        assertFalse(playQueueManager.hasPrevious())
    }

    @Test
    fun `hasPrevious returns false for empty queue`() {
        assertFalse(playQueueManager.hasPrevious())
    }

    @Test
    fun `removeFromQueue with track before current adjusts index`() {
        playQueueManager.setQueue(testTracks, "2") // currentIndex = 1

        val result = playQueueManager.removeFromQueue(0) // Remove Track 1

        assertNotNull(result)
        assertEquals(false, result.wasCurrentTrack)
        assertEquals(0, playQueueManager.queueState.value.currentIndex) // Index decreased
        assertEquals("2", result.newCurrentTrack?.id) // Track 2 still current
        assertEquals(2, playQueueManager.queueState.value.tracks.size)
    }

    @Test
    fun `removeFromQueue with current track keeps index same position`() {
        playQueueManager.setQueue(testTracks, "2") // currentIndex = 1

        val result = playQueueManager.removeFromQueue(1) // Remove Track 2 (current)

        assertNotNull(result)
        assertEquals(true, result.wasCurrentTrack)
        assertEquals(1, playQueueManager.queueState.value.currentIndex) // Index stays same
        assertEquals("3", result.newCurrentTrack?.id) // Track 3 moved into position
        assertEquals(2, playQueueManager.queueState.value.tracks.size)
    }

    @Test
    fun `removeFromQueue with track after current leaves index unchanged`() {
        playQueueManager.setQueue(testTracks, "2") // currentIndex = 1

        val result = playQueueManager.removeFromQueue(2) // Remove Track 3

        assertNotNull(result)
        assertEquals(false, result.wasCurrentTrack)
        assertEquals(1, playQueueManager.queueState.value.currentIndex) // Index unchanged
        assertEquals("2", result.newCurrentTrack?.id) // Track 2 still current
        assertEquals(2, playQueueManager.queueState.value.tracks.size)
    }

    @Test
    fun `removeFromQueue with last track returns empty queue`() {
        playQueueManager.setQueue(listOf(testTracks[0]), "1")

        val result = playQueueManager.removeFromQueue(0)

        assertNotNull(result)
        assertEquals(true, result.wasCurrentTrack)
        assertNull(result.newCurrentTrack)
        assertEquals(0, playQueueManager.queueState.value.tracks.size)
        assertEquals(-1, playQueueManager.queueState.value.currentIndex)
    }

    @Test
    fun `removeFromQueue with invalid index returns null`() {
        playQueueManager.setQueue(testTracks, "1")

        val result = playQueueManager.removeFromQueue(-1)

        assertNull(result)
        assertEquals(3, playQueueManager.queueState.value.tracks.size) // Unchanged
    }

    @Test
    fun `removeFromQueue with index out of bounds returns null`() {
        playQueueManager.setQueue(testTracks, "1")

        val result = playQueueManager.removeFromQueue(10)

        assertNull(result)
        assertEquals(3, playQueueManager.queueState.value.tracks.size) // Unchanged
    }

    @Test
    fun `clearQueue returns current state and empties queue`() {
        playQueueManager.setQueue(testTracks, "1")

        val previousState = playQueueManager.clearQueue()

        // Verify previous state returned correctly
        assertEquals(testTracks, previousState.tracks)
        assertEquals(0, previousState.currentIndex)

        // Verify queue is now empty
        assertTrue(playQueueManager.queueState.value.tracks.isEmpty())
        assertEquals(-1, playQueueManager.queueState.value.currentIndex)
    }

    @Test
    fun `restoreQueue restores complete state`() {
        val savedState = PlayQueueState(tracks = testTracks, currentIndex = 1)

        playQueueManager.restoreQueue(savedState)

        // Verify complete state restored
        assertEquals(testTracks, playQueueManager.queueState.value.tracks)
        assertEquals(1, playQueueManager.queueState.value.currentIndex)
        assertEquals("2", playQueueManager.queueState.value.tracks[1].id)
    }

    @Test
    fun `clearQueue when already empty returns empty state`() {
        val previousState = playQueueManager.clearQueue()

        // Verify empty state returned
        assertTrue(previousState.tracks.isEmpty())
        assertEquals(-1, previousState.currentIndex)

        // Verify queue remains empty
        assertTrue(playQueueManager.queueState.value.tracks.isEmpty())
    }

    @Test
    fun `clearAndRestore preserves original state`() {
        playQueueManager.setQueue(testTracks, "2")

        // Clear and immediately restore
        val savedState = playQueueManager.clearQueue()
        playQueueManager.restoreQueue(savedState)

        // Verify original state completely restored
        assertEquals(3, playQueueManager.queueState.value.tracks.size)
        assertEquals(1, playQueueManager.queueState.value.currentIndex)
        assertEquals("2", playQueueManager.getCurrentTrack()?.id)
    }

    @Test
    fun `multipleClearOperations each returns correct state`() {
        // First queue
        playQueueManager.setQueue(listOf(testTracks[0]), "1")
        val state1 = playQueueManager.clearQueue()

        // Second queue
        playQueueManager.setQueue(listOf(testTracks[1], testTracks[2]), "2")
        val state2 = playQueueManager.clearQueue()

        // Verify each saved state is independent
        assertEquals(1, state1.tracks.size)
        assertEquals(2, state2.tracks.size)
        assertEquals("1", state1.tracks[0].id)
        assertEquals("2", state2.tracks[0].id)
    }

    @Test
    fun `reorderTrack moves track correctly when not affecting current track`() {
        val tracks = listOf(
            TrackItem(id = "1", name = "Track 1", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "3:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "2", name = "Track 2", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "4:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "3", name = "Track 3", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "5:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "4", name = "Track 4", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "6:00",
                fileType = "mp3", album = "", publishDate = "")
        )

        playQueueManager.setQueue(tracks, "3") // Current track is index 2

        // Move track 0 to index 1 (doesn't affect current track at index 2)
        val result = playQueueManager.reorderTrack(0, 1)

        assertTrue(result)
        val state = playQueueManager.queueState.value
        assertEquals("2", state.tracks[0].id)
        assertEquals("1", state.tracks[1].id)
        assertEquals("3", state.tracks[2].id)
        assertEquals(2, state.currentIndex) // Unchanged
    }

    @Test
    fun `reorderTrack updates currentIndex when moving current track`() {
        val tracks = listOf(
            TrackItem(id = "1", name = "Track 1", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "3:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "2", name = "Track 2", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "4:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "3", name = "Track 3", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "5:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "4", name = "Track 4", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "6:00",
                fileType = "mp3", album = "", publishDate = "")
        )

        playQueueManager.setQueue(tracks, "2") // Current track is index 1

        // Move current track from index 1 to index 3
        val result = playQueueManager.reorderTrack(1, 3)

        assertTrue(result)
        val state = playQueueManager.queueState.value
        assertEquals("1", state.tracks[0].id)
        assertEquals("3", state.tracks[1].id)
        assertEquals("4", state.tracks[2].id)
        assertEquals("2", state.tracks[3].id)
        assertEquals(3, state.currentIndex) // Followed the track
    }

    @Test
    fun `reorderTrack adjusts currentIndex when moving track from before to after current`() {
        val tracks = listOf(
            TrackItem(id = "1", name = "Track 1", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "3:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "2", name = "Track 2", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "4:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "3", name = "Track 3", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "5:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "4", name = "Track 4", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "6:00",
                fileType = "mp3", album = "", publishDate = "")
        )

        playQueueManager.setQueue(tracks, "3") // Current track is index 2

        // Move track from index 0 to index 3 (crosses current track)
        val result = playQueueManager.reorderTrack(0, 3)

        assertTrue(result)
        val state = playQueueManager.queueState.value
        assertEquals("2", state.tracks[0].id)
        assertEquals("3", state.tracks[1].id)
        assertEquals("4", state.tracks[2].id)
        assertEquals("1", state.tracks[3].id)
        assertEquals(1, state.currentIndex) // Shifted down
    }

    @Test
    fun `reorderTrack adjusts currentIndex when moving track from after to before current`() {
        val tracks = listOf(
            TrackItem(id = "1", name = "Track 1", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "3:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "2", name = "Track 2", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "4:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "3", name = "Track 3", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "5:00",
                fileType = "mp3", album = "", publishDate = ""),
            TrackItem(id = "4", name = "Track 4", artists = emptyList(),
                albumImageUrl = "", previewUrl = "", duration = "6:00",
                fileType = "mp3", album = "", publishDate = "")
        )

        playQueueManager.setQueue(tracks, "2") // Current track is index 1

        // Move track from index 3 to index 0 (crosses current track)
        val result = playQueueManager.reorderTrack(3, 0)

        assertTrue(result)
        val state = playQueueManager.queueState.value
        assertEquals("4", state.tracks[0].id)
        assertEquals("1", state.tracks[1].id)
        assertEquals("2", state.tracks[2].id)
        assertEquals("3", state.tracks[3].id)
        assertEquals(2, state.currentIndex) // Shifted up
    }

    @Test
    fun `reorderTrack returns false for invalid indices`() {
        playQueueManager.setQueue(testTracks.take(2), "1")

        assertFalse(playQueueManager.reorderTrack(-1, 1)) // Negative fromIndex
        assertFalse(playQueueManager.reorderTrack(0, -1)) // Negative toIndex
        assertFalse(playQueueManager.reorderTrack(5, 1)) // Out of bounds fromIndex
        assertFalse(playQueueManager.reorderTrack(0, 5)) // Out of bounds toIndex
        assertFalse(playQueueManager.reorderTrack(1, 1)) // Same index
    }

    @Test
    fun `reorderTrack maintains queue state when returning false`() {
        playQueueManager.setQueue(testTracks.take(2), "2")
        val originalState = playQueueManager.queueState.value

        playQueueManager.reorderTrack(-1, 1) // Invalid operation

        val newState = playQueueManager.queueState.value
        assertEquals(originalState.tracks, newState.tracks)
        assertEquals(originalState.currentIndex, newState.currentIndex)
    }
}
