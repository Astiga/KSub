package fm.ksub.network

import platform.UIKit.UIDevice

actual fun getPlatformInfo(): String {
    val device = UIDevice.currentDevice
    val systemName = device.systemName ?: "iOS"
    val systemVersion = device.systemVersion ?: "Unknown"
    val model = device.model ?: "UnknownModel"
    return "$systemName $systemVersion; $model"
}
