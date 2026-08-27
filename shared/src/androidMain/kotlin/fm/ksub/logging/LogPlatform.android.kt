package fm.ksub.logging

import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.io.files.Path
import java.io.File
import fm.ksub.utils.getPlatformContext

actual fun logDirectory(): Path {
    val context = getPlatformContext().applicationContext
    val logDir = File(context.cacheDir, "logs").apply { mkdirs() }
    return Path(logDir.absolutePath)
}

actual fun shareLogFiles(filePaths: List<String>) {
    if (filePaths.isEmpty()) return

    val context = getPlatformContext().applicationContext
    val uris = ArrayList<Uri>()
    for (path in filePaths) {
        val file = File(path)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        uris.add(uri)
    }

    val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "text/plain"
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    val chooser = Intent.createChooser(intent, "Share logs").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    context.startActivity(chooser)
}
