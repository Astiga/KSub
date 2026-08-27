package fm.ksub.brand

import androidx.compose.material3.ColorScheme
import org.jetbrains.compose.resources.DrawableResource

/**
 * Single test double for [BrandConfig]. The hosts are constructor params because they are
 * the only values tests vary; everything else is an inert default. [coverArtPlaceholder] throws so
 * that a test which unexpectedly reads it fails loudly rather than passing on a dummy resource.
 */
class FakeBrandConfig(
    override val subsonicHost: String? = null,
    override val defaultSubsonicHost: String? = null
) : BrandConfig {
    override val serviceName: String = "Test"
    override val coverArtPlaceholder: DrawableResource get() = throw NotImplementedError()
    override val loginWordmark: DrawableResource? = null
    override val lightColorScheme: ColorScheme? = null
    override val darkColorScheme: ColorScheme? = null
}
