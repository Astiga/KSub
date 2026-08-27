package fm.ksub.brand

import androidx.compose.material3.ColorScheme
import fm.ksub.shared.generated.resources.Res
import fm.ksub.shared.generated.resources.ic_placeholder_generic
import fm.ksub.shared.generated.resources.ic_placeholder_generic_light
import org.jetbrains.compose.resources.DrawableResource

/**
 * Generic, brand-neutral default. KSub ships this; a branded overlay binds its own
 * implementation instead. KSub has no central host, so [subsonicHost] is null (host field shown);
 * [defaultSubsonicHost] is empty unless a developer sets `ksub.baseUrl` in local.properties (folded
 * in via the generated [KSubBuildConfig]). Neither palette is pinned — KSub follows the system
 * light/dark setting and uses the M3 Baseline scheme for whichever mode results (see
 * `MusicAppTheme`).
 */
class KSubBrandConfig : BrandConfig {
    override val serviceName: String = "KSub"
    override val subsonicHost: String? = null
    override val defaultSubsonicHost: String? = KSubBuildConfig.DEV_BASE_URL
    override val coverArtPlaceholder: DrawableResource = Res.drawable.ic_placeholder_generic
    override val coverArtPlaceholderLight: DrawableResource? = Res.drawable.ic_placeholder_generic_light
    override val loginWordmark: DrawableResource? = null
    override val lightColorScheme: ColorScheme? = null
    override val darkColorScheme: ColorScheme? = null
}
