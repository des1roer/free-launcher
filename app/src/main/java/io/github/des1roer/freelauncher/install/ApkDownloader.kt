package io.github.des1roer.freelauncher.install

import io.github.des1roer.freelauncher.github.ReleaseAsset
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

class ApkDownloader(private val cacheDir: File) {

    suspend fun download(
        asset: ReleaseAsset,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val dest = File(cacheDir, asset.name)
        val connection = (URL(asset.downloadUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
        }
        val expected = asset.sizeBytes.takeIf { it > 0 } ?: connection.contentLengthLong
        connection.inputStream.use { input ->
            dest.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var total = 0L
                while (currentCoroutineContext().isActive) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    output.write(buffer, 0, read)
                    total += read
                    onProgress(total, expected)
                }
            }
        }
        dest
    }
}
