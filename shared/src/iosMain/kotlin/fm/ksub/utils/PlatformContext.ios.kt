package fm.ksub.utils

/**
 * Platform context for iOS.
 */
actual class PlatformContext

/**
 * Get the platform context for iOS.
 */
actual fun getPlatformContext(): PlatformContext {
    return PlatformContext()
}
