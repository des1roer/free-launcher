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
    ): File = downloadAll(listOf(asset), onProgress).single()

    /** Downloads [assets] one after another, reporting progress over their combined size. */
    suspend fun downloadAll(
        assets: List<ReleaseAsset>,
        onProgress: (bytesRead: Long, totalBytes: Long) -> Unit,
    ): List<File> = withContext(Dispatchers.IO) {
        val knownTotal = if (assets.all { it.sizeBytes > 0 }) assets.sumOf { it.sizeBytes } else -1L
        val files = mutableListOf<File>()
        var done = 0L
        try {
            for (asset in assets) {
                val dest = File(cacheDir, asset.name)
                files += dest
                val connection = (URL(asset.downloadUrl).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                }
                try {
                    val total = if (knownTotal > 0 || assets.size > 1) knownTotal else connection.contentLengthLong
                    connection.inputStream.use { input ->
                        dest.outputStream().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            while (currentCoroutineContext().isActive) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                output.write(buffer, 0, read)
                                done += read
                                onProgress(done, total)
                            }
                        }
                    }
                } finally {
                    connection.disconnect()
                }
            }
        } catch (e: Throwable) {
            files.forEach(File::delete)
            throw e
        }
        files
    }
}
