package fm.ksub

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import com.arkivanov.decompose.defaultComponentContext
import fm.ksub.brand.BrandConfig
import fm.ksub.decompose.MusicRootImpl
import fm.ksub.utils.initializePlatformContext
import org.koin.core.context.GlobalContext

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
        } else {
            // Permission denied, inform the user about the consequences
            Toast.makeText(
                this,
                "Notification permission denied. You won't receive notifications.",
                Toast.LENGTH_LONG
            )
                .show()
        }
    }

    private fun askNotificationPermission() {
        // This is only necessary for API level >= 33 (TIRAMISU)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> Unit

                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                    // Explain to the user why the app needs this permission
                    Toast.makeText(
                        this,
                        "Notification permission is needed to show playback controls and updates",
                        Toast.LENGTH_LONG
                    ).show()
                    // Then request the permission
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }

                else -> {
                    // Directly ask for the permission
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        //WindowCompat.setDecorFitsSystemWindows(window, false)
        applySystemBars()

        initializePlatformContext(applicationContext)

        askNotificationPermission()

        val root = MusicRootImpl(
            componentContext = defaultComponentContext()
        )
        setContent {
            MainAndroid(root)
        }
    }

    /**
     * System-bar styling follows the scheme the app resolves, not the system light/dark setting
     * directly: a brand can pin a dark scheme while the system is in light mode, and following the
     * setting would give it dark status-bar icons on a dark background. Must match
     * `resolvedColorScheme` in MusicAppTheme.kt. Re-runs on light/dark toggles because the activity
     * is recreated (no uiMode configChanges in either manifest).
     */
    private fun applySystemBars() {
        val brandConfig = GlobalContext.get().get<BrandConfig>()
        val darkMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val scheme = when {
            darkMode -> brandConfig.darkColorScheme ?: darkColorScheme()
            else -> brandConfig.lightColorScheme ?: lightColorScheme()
        }
        val schemeIsDark = scheme.background.luminance() < 0.5f
        val barStyle = if (schemeIsDark) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        // Pre-Compose window background: the theme is a fixed dark parent, which would flash dark
        // behind a light-mode launch before the first frame. Paint the resolved background instead
        // — this also keeps a pinned-dark brand dark in both modes.
        window.setBackgroundDrawable(ColorDrawable(scheme.background.toArgb()))
    }
}
