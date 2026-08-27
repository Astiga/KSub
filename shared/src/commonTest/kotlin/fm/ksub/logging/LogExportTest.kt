package fm.ksub.logging

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LogExportTest {

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun exportLogsWithFeedback_emptyPaths_showsNoLogsSnackbarAndDoesNotShare() = runTest {
        // Arrange
        val snackbarHostState = SnackbarHostState()
        var shareInvoked = false
        val scope = CoroutineScope(Dispatchers.Main)

        // Act
        exportLogsWithFeedback(
            scope = scope,
            snackbarHostState = snackbarHostState,
            preparingMessage = "Preparing logs…",
            noLogsMessage = "No logs to export",
            filePathsProvider = { emptyList() },
            shareAction = { shareInvoked = true }
        )
        advanceUntilIdle()

        // Assert
        assertTrue(!shareInvoked, "shareAction should NOT be invoked when paths are empty")
        val snackbarData = snackbarHostState.currentSnackbarData
        assertNotNull(snackbarData, "Snackbar should be showing")
        assertEquals("No logs to export", snackbarData.visuals.message)
    }

    @Test
    fun exportLogsWithFeedback_nonEmptyPaths_showsPreparingSnackbarAndShares() = runTest {
        // Arrange
        val snackbarHostState = SnackbarHostState()
        var sharedPaths: List<String>? = null
        val scope = CoroutineScope(Dispatchers.Main)

        // Act
        exportLogsWithFeedback(
            scope = scope,
            snackbarHostState = snackbarHostState,
            preparingMessage = "Preparing logs…",
            noLogsMessage = "No logs to export",
            filePathsProvider = { listOf("/tmp/ksub.log") },
            shareAction = { sharedPaths = it }
        )
        advanceUntilIdle()

        // Assert
        assertNotNull(sharedPaths, "shareAction should be invoked with the paths")
        assertEquals(listOf("/tmp/ksub.log"), sharedPaths)
        val snackbarData = snackbarHostState.currentSnackbarData
        assertNotNull(snackbarData, "Snackbar should be showing")
        assertEquals("Preparing logs…", snackbarData.visuals.message)
    }
}
