package io.github.des1roer.freelauncher.install

import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.archivers.zip.ZipArchiveInputStream
import org.apache.commons.compress.utils.MultiReadOnlySeekableByteChannel

/** The APK inside a `.7z` release asset (or a 7z split into `.7z.001`, `.7z.002`, ... volumes),
 * streamed out without unpacking it to disk. The APK is either a single `.apk` or a split set
 * packed as `.apks` (a zip of `base.apk` and its split APKs). */
class ArchivedApk private constructor(
    private val archive: SevenZFile,
    val name: String,
    val size: Long,
) : Closeable {

    val isSplitSet: Boolean get() = name.endsWith(SPLIT_SET_SUFFIX, ignoreCase = true)

    /** Calls [write] for every APK in the archive with its install-session name, its size and a
     * stream of its bytes, which [write] must read to the end. */
    fun forEachApk(
        onProgress: (read: Long, total: Long) -> Unit,
        write: (name: String, size: Long, input: InputStream) -> Unit,
    ) {
        val source = EntryStream(onProgress)
        if (!isSplitSet) {
            write("apk", size, source)
            if (source.read != size) throw IOException("$name: unpacked ${source.read} of $size bytes")
            return
        }
        val splits = ZipArchiveInputStream(source)
        var count = 0
        while (true) {
            val entry = splits.nextEntry ?: break
            if (entry.isDirectory || !entry.name.endsWith(".apk", ignoreCase = true)) continue
            val counted = CountingStream(splits)
            write(entry.name.substringAfterLast('/').dropLast(4), entry.size, counted)
            if (entry.size >= 0 && counted.read != entry.size) {
                throw IOException("${entry.name}: unpacked ${counted.read} of ${entry.size} bytes")
            }
            count++
        }
        if (count == 0) throw IOException("No APK inside $name")
    }

    override fun close() = archive.close()

    private inner class EntryStream(private val onProgress: (Long, Long) -> Unit) : InputStream() {
        var read = 0L

        override fun read(): Int {
            val byte = archive.read()
            if (byte >= 0) advance(1)
            return byte
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            val count = archive.read(b, off, len)
            if (count > 0) advance(count)
            return count
        }

        private fun advance(count: Int) {
            read += count
            onProgress(read, size)
        }
    }

    private class CountingStream(private val input: InputStream) : InputStream() {
        var read = 0L

        override fun read(): Int = input.read().also { if (it >= 0) read++ }

        override fun read(b: ByteArray, off: Int, len: Int): Int =
            input.read(b, off, len).also { if (it > 0) read += it }
    }

    companion object {
        private const val SPLIT_SET_SUFFIX = ".apks"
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
                    if (!entry.isDirectory && isApk(entry.name)) {
                        return ArchivedApk(archive, entry.name, entry.size)
                    }
                }
            } catch (e: Throwable) {
                archive.close()
                throw e
            }
        }

        private fun isApk(name: String): Boolean =
            name.endsWith(".apk", ignoreCase = true) || name.endsWith(SPLIT_SET_SUFFIX, ignoreCase = true)
    }
}
