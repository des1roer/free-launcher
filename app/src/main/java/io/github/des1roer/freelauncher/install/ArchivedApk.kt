package io.github.des1roer.freelauncher.install

import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.OutputStream
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.utils.MultiReadOnlySeekableByteChannel

/** The single APK inside a `.apk.7z` release asset (or a 7z split into `.7z.001`, `.7z.002`, ...
 * volumes), streamed out without unpacking it to disk. */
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
        private val ARCHIVE_NAME = Regex("""\.7z(\.001)?$""", RegexOption.IGNORE_CASE)

        fun isArchive(file: File): Boolean = ARCHIVE_NAME.containsMatchIn(file.name)

        @Throws(IOException::class)
        fun open(file: File): ArchivedApk = open(listOf(file))

        /** [volumes] are the parts of one archive in order; a plain archive is a single volume. */
        @Throws(IOException::class)
        fun open(volumes: List<File>): ArchivedApk {
            val builder = SevenZFile.builder()
            val archive = if (volumes.size == 1) {
                builder.setFile(volumes.single()).get()
            } else {
                builder.setSeekableByteChannel(MultiReadOnlySeekableByteChannel.forFiles(*volumes.toTypedArray())).get()
            }
            try {
                while (true) {
                    val entry = archive.nextEntry ?: throw IOException("No APK inside ${volumes.first().name}")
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
