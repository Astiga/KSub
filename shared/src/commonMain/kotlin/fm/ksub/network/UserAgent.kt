package fm.ksub.network

expect fun getPlatformInfo(): String

fun generateUserAgent(clientName: String): String {
    val platformInfo = getPlatformInfo()
    return "$clientName ($platformInfo)"
}
