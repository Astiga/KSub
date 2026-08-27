package fm.ksub.network

import android.os.Build

actual fun getPlatformInfo(): String {
    val manufacturer = Build.MANUFACTURER ?: "Unknown"
    val model = Build.MODEL ?: "Unknown"
    val version = Build.VERSION.RELEASE ?: "Unknown"
    return "Android $version; $manufacturer $model"
}
