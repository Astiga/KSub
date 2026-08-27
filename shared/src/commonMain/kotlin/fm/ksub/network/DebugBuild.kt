package fm.ksub.network

/**
 * True when the app is built in a debug configuration. Used to gate development-only
 * behaviour (e.g. brand host defaulting resolved through [BaseUrlProvider]) so
 * release/distribution builds always target production, even on a developer's machine.
 */
expect fun isDebugBuild(): Boolean
