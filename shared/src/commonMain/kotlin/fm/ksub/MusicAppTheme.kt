package fm.ksub

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fm.ksub.brand.BrandConfig

/**
 * The scheme the app resolves right now: the system light/dark setting picks the variant, and a
 * pinned brand palette wins over the M3 Baseline scheme for whichever mode is active. A brand
 * that pins the same scheme to both properties stays on it in both modes. Also read by the Android
 * system-bar styling, which must follow the *resolved* scheme, not the system setting directly.
 */
@Composable
internal fun resolvedColorScheme(brandConfig: BrandConfig): ColorScheme = when {
    isSystemInDarkTheme() -> brandConfig.darkColorScheme ?: darkColorScheme()
    else -> brandConfig.lightColorScheme ?: lightColorScheme()
}

@Composable
internal fun MusicAppTheme(
    brandConfig: BrandConfig,
    content: @Composable () -> Unit
) {
    val colors = resolvedColorScheme(brandConfig)

    val typography = Typography(
        bodyLarge = TextStyle(
            fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 16.sp
        )
    )
    val shapes = Shapes(
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(4.dp),
        large = RoundedCornerShape(0.dp)
    )

    MaterialTheme(
        colorScheme = colors, typography = typography, shapes = shapes, content = content
    )
}
