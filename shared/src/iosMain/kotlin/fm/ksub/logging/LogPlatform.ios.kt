package fm.ksub.logging

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.io.files.Path
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIColor
import platform.UIKit.UISceneActivationStateForegroundActive
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowLevelAlert
import platform.UIKit.UIWindowScene
import platform.UIKit.popoverPresentationController
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_MSEC
import platform.darwin.dispatch_after
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_time

@OptIn(ExperimentalForeignApi::class)
actual fun logDirectory(): Path {
    val cacheDirectory: NSURL? = NSFileManager.defaultManager.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )
    val path = requireNotNull(cacheDirectory).path
    requireNotNull(path)
    return Path(path)
}

// Retains the dedicated presentation window for the lifetime of the share sheet. Without a
// strong reference the window deallocates immediately and the sheet is dismissed.
private var shareWindow: UIWindow? = null

@OptIn(ExperimentalForeignApi::class)
actual fun shareLogFiles(filePaths: List<String>) {
    if (filePaths.isEmpty()) return

    val urls = filePaths.mapNotNull { NSURL.fileURLWithPath(it) }
    if (urls.isEmpty()) return

    // `presentViewController` blocks the main thread for ~1s while UIKit builds the share
    // sheet (extension enumeration + LaunchServices lookups — confirmed on device). We
    // cannot move that off the main thread, and the feedback Snackbar coroutine and a plain
    // dispatch_async present block drain on the main queue back-to-back with no frame
    // committed in between — so the "Preparing logs…" feedback never paints before the
    // freeze. Deferring presentation by a short delay lets the run loop render the Snackbar
    // FIRST, then pays the unavoidable presentation cost. The added latency is negligible
    // next to the ~1s present and imperceptible to the user.
    dispatch_after(
        dispatch_time(DISPATCH_TIME_NOW, FEEDBACK_PAINT_DELAY_MS * NSEC_PER_MSEC.toLong()),
        dispatch_get_main_queue()
    ) {
        // Compose Multiplatform hosts the whole UI in a single `ComposeLayersViewController`.
        // Presenting a UIKit modal directly from it is unreliable — the presentation can
        // silently never complete, and Compose's Metal layer can render over the sheet. So we
        // present from a dedicated, transparent UIWindow placed above the Compose window. This
        // guarantees a clean presenter that is on top of everything.
        val windowScene = activeWindowScene() ?: return@dispatch_after

        val window = UIWindow(windowScene = windowScene)
        val host = UIViewController()
        window.rootViewController = host
        window.backgroundColor = UIColor.clearColor
        window.windowLevel = UIWindowLevelAlert + 1
        window.makeKeyAndVisible()
        shareWindow = window

        val activityViewController = UIActivityViewController(
            activityItems = urls,
            applicationActivities = null
        )

        // Tear the dedicated window down once the sheet is dismissed, releasing it back to the
        // app's own key window.
        activityViewController.completionWithItemsHandler = { _, _, _, _ ->
            window.setHidden(true)
            shareWindow = null
        }

        // iPad popover support — anchor to the host view (accessing `view` loads it, so it is
        // non-null here).
        val hostView = host.view
        activityViewController.popoverPresentationController?.let { popover ->
            popover.sourceView = hostView
            if (hostView != null) {
                popover.sourceRect = hostView.bounds
            }
        }

        host.presentViewController(activityViewController, animated = true, completion = null)
    }
}

// Resolves the foreground-active window scene (falling back to any window scene), needed to
// anchor a new UIWindow in this scene-based SwiftUI app.
@OptIn(ExperimentalForeignApi::class)
private fun activeWindowScene(): UIWindowScene? {
    val windowScenes = UIApplication.sharedApplication.connectedScenes
        .filterIsInstance<UIWindowScene>()
    return windowScenes.firstOrNull {
        it.activationState == UISceneActivationStateForegroundActive
    } ?: windowScenes.firstOrNull()
}

// Long enough for the run loop to commit the feedback Snackbar frame (several frames at
// 60/120Hz) before the blocking presentation; short enough to feel instant.
private const val FEEDBACK_PAINT_DELAY_MS = 100L
