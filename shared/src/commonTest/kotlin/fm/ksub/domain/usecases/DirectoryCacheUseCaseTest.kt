package fm.ksub.domain.usecases

import fm.ksub.domain.usecases.DirectoryCacheUseCaseImpl
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import fm.ksub.network.models.subsonic.MusicDirectoryChild

class DirectoryCacheUseCaseTest {

    @Test
    fun testStoreAndRetrieveDirectoryContents() {
        val useCase = DirectoryCacheUseCaseImpl()
        val directoryId = "test-directory"
        val contents = listOf(
            MusicDirectoryChild(
                id = "child1",
                title = "Child 1",
                isDir = true,
                parent = directoryId,
                artist = null,
                coverArt = null,
                streamingLink = null
            ),
            MusicDirectoryChild(
                id = "child2",
                title = "Child 2",
                isDir = false,
                parent = directoryId,
                artist = "Artist 2",
                coverArt = "coverArt2",
                streamingLink = "streamingLink2"
            )
        )

        useCase.storeDirectoryContents(directoryId, contents)
        val retrievedContents = useCase.getDirectoryContents(directoryId)

        assertEquals(contents, retrievedContents)
        assertEquals(2, retrievedContents?.size)
        assertEquals("child1", retrievedContents?.get(0)?.id)
        assertEquals("Child 1", retrievedContents?.get(0)?.title)
        assertTrue(retrievedContents?.get(0)?.isDir == true)
        assertEquals("child2", retrievedContents?.get(1)?.id)
        assertEquals("Child 2", retrievedContents?.get(1)?.title)
        assertFalse(retrievedContents?.get(1)?.isDir == true)
        assertEquals("Artist 2", retrievedContents?.get(1)?.artist)
    }

    @Test
    fun testHasDirectoryContents() {
        val useCase = DirectoryCacheUseCaseImpl()
        val directoryId = "test-directory"
        val contents = listOf(
            MusicDirectoryChild(
                id = "child1",
                title = "Child 1",
                isDir = true,
                parent = directoryId,
                artist = null,
                coverArt = null,
                streamingLink = null
            )
        )

        assertFalse(useCase.hasDirectoryContents(directoryId))

        useCase.storeDirectoryContents(directoryId, contents)
        assertTrue(useCase.hasDirectoryContents(directoryId))
    }

    @Test
    fun testRetrieveNonExistentDirectoryContents() {
        val useCase = DirectoryCacheUseCaseImpl()
        val directoryId = "non-existent-directory"

        val retrievedContents = useCase.getDirectoryContents(directoryId)

        assertNull(retrievedContents)
    }

    @Test
    fun testOverwriteExistingDirectoryContents() {
        val useCase = DirectoryCacheUseCaseImpl()
        val directoryId = "test-directory"
        val initialContents = listOf(
            MusicDirectoryChild(
                id = "child1",
                title = "Child 1",
                isDir = true,
                parent = directoryId,
                artist = null,
                coverArt = null,
                streamingLink = null
            )
        )
        val newContents = listOf(
            MusicDirectoryChild(
                id = "child2",
                title = "Child 2",
                isDir = false,
                parent = directoryId,
                artist = "Artist 2",
                coverArt = "coverArt2",
                streamingLink = "streamingLink2"
            ),
            MusicDirectoryChild(
                id = "child3",
                title = "Child 3",
                isDir = true,
                parent = directoryId,
                artist = null,
                coverArt = null,
                streamingLink = null
            )
        )

        useCase.storeDirectoryContents(directoryId, initialContents)
        val initialRetrievedContents = useCase.getDirectoryContents(directoryId)

        assertEquals(initialContents, initialRetrievedContents)
        assertEquals(1, initialRetrievedContents?.size)

        useCase.storeDirectoryContents(directoryId, newContents)
        val newRetrievedContents = useCase.getDirectoryContents(directoryId)

        assertEquals(newContents, newRetrievedContents)
        assertEquals(2, newRetrievedContents?.size)
        assertEquals("child2", newRetrievedContents?.get(0)?.id)
        assertEquals("child3", newRetrievedContents?.get(1)?.id)
    }
}