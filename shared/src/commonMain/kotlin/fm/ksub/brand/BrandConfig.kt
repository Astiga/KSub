package fm.ksub.brand

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.input.KeyboardType
import fm.ksub.resolvedColorScheme
import org.jetbrains.compose.resources.DrawableResource

/**
 * Brand surface for the white-label build. Bound in Koin by whichever app starts the graph
 * (KSub binds [KSubBrandConfig]; a branded overlay binds its own). `commonModule` stays
 * brand-free.
 */
interface BrandConfig {
    val serviceName: String
    /**
     * Internal/client identity — the Subsonic `c=` param, HTTP User-Agent, and log tag.
     * Defaults to [serviceName]; override only when the client's own name diverges from the
     * service it connects to (see the overlay's `BrandConfig` implementation).
     */
    val clientName: String get() = serviceName
    /** Pinned host. Non-null → login host field hidden, this is the fixed base URL. Null → field shown. */
    val subsonicHost: String?
    /** Pre-fill default for the host field when shown (from local.properties). May be null/empty. */
    val defaultSubsonicHost: String?
    /** Cover-art placeholder while artwork loads or fails. A `DrawableResource` cannot read the `ColorScheme`, so a scheme-dependent asset needs a light variant too — see [coverArtPlaceholderLight]. */
    val coverArtPlaceholder: DrawableResource
    /**
     * Light-scheme variant of [coverArtPlaceholder]. Null → the placeholder is scheme-independent
     * (a brand logo) and [coverArtPlaceholder] is used in both modes. A `DrawableResource` cannot
     * read the `ColorScheme`, so the variant is selected against the resolved scheme's background
     * luminance (see [coverArtPlaceholderForScheme]).
     */
    val coverArtPlaceholderLight: DrawableResource? get() = null
    /** Login-screen wordmark. Null → LoginScreen renders no wordmark image. */
    val loginWordmark: DrawableResource?
    /**
     * Pinned palettes, chosen by the system light/dark setting (see `MusicAppTheme`). A brand pins
     * both or neither: a lone light or dark scheme is not a state worth supporting, so the two
     * properties must be set together. Null in both → the M3 Baseline scheme for the current mode.
     */
    val lightColorScheme: ColorScheme?
    val darkColorScheme: ColorScheme?
    val loginFooterSlot: (@Composable () -> Unit)? get() = null
    /**
     * Every user-facing string that varies by brand. Defaults to KSub's generic wording; a brand
     * whose product language differs subclasses [KSubBrandStrings] and overrides what it forks.
     * Code identifiers are unaffected.
     */
    val strings: BrandStrings get() = KSubBrandStrings.Default
    /**
     * Keyboard for the login account-identifier field. Not a string, so it does not belong in
     * [BrandStrings]. KSub signs in with a Subsonic username, so plain text; a brand whose
     * identifier is an email address overrides it.
     */
    val loginUsernameKeyboardType: KeyboardType get() = KeyboardType.Text
}

/**
 * The cover-art placeholder for the scheme the app resolved: the light variant when that scheme is
 * light and the brand supplies one, else [BrandConfig.coverArtPlaceholder]. Call sites must use
 * this rather than reading the property directly, or KSub shows a dark block on a light screen.
 * Follows the *resolved* scheme, not the system setting, so a pinned-dark brand keeps its own
 * placeholder in both modes.
 */
@Composable
fun BrandConfig.coverArtPlaceholderForScheme(): DrawableResource {
    val schemeIsDark = resolvedColorScheme(this).background.luminance() < 0.5f
    return if (schemeIsDark) coverArtPlaceholder
    else coverArtPlaceholderLight ?: coverArtPlaceholder
}
