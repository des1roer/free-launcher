package io.github.des1roer.freelauncher.install

import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.OutputStream
import org.apache.commons.compress.archivers.sevenz.SevenZFile

/** The single APK inside a `.apk.7z` release asset, streamed out without unpacking it to disk. */
class ArchivedApk private constructor(
    private val archive: SevenZFile,
    val name: String,
    val size: Long,
) : Closeable {

    fun copyTo(output: OutputStream, onProgress: (written: Long, total: Long) -> Unit) {
        val buffer = ByteArray(256 * 1024)
        var written = 0L
        while (true) {
            val read = archive.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            written += read
            onProgress(written, size)
        }
        if (written != size) throw IOException("$name: unpacked $written of $size bytes")
    }

    override fun close() = archive.close()

    companion object {
        fun isArchive(file: File): Boolean = file.name.endsWith(".7z", ignoreCase = true)

        @Throws(IOException::class)
        fun open(file: File): ArchivedApk {
            val archive = SevenZFile.builder().setFile(file).get()
            try {
                while (true) {
                    val entry = archive.nextEntry ?: throw IOException("No APK inside ${file.name}")
                    if (!entry.isDirectory && entry.name.endsWith(".apk", ignoreCase = true)) {
                        return ArchivedApk(archive, entry.name, entry.size)
                    }
                }
            } catch (e: Throwable) {
                archive.close()
                throw e
            }
        }
    }
}
