package io.github.des1roer.freelauncher.install

import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.zip.ZipFile

/**
 * An OBB patch kit as published by xcom2-gold: `payload/regions.txt` lists the 64 KiB-block
 * regions of the game's OBB files with their SHA-1 before and after the patch, `payload/mod/`
 * holds the patched bytes and `payload/known.txt` the SHA-1 of regions written by older kits,
 * which may be overwritten too. Mirrors the kit's own `apply.sh`: every region is checked before
 * anything is written, so a different game version is left untouched, and every write is verified.
 */
class ObbPatchKit private constructor(
    val regions: List<Region>,
    private val known: Set<Pair<String, String>>,
    private val blobs: Map<String, ByteArray>,
) {

    data class Region(
        val file: Int,
        val startBlock: Long,
        val blockCount: Int,
        val originalSha1: String,
        val patchedSha1: String,
        val blob: String,
    ) {
        val offset: Long get() = startBlock * BLOCK
        val length: Long get() = blockCount.toLong() * BLOCK
    }

    /** Writes the patch into [targets] (indexed by [Region.file]); returns how many regions changed. */
    @Throws(IOException::class)
    fun apply(targets: List<File>, onProgress: (Float) -> Unit = {}): Int {
        val todo = regions.filter { region ->
            val current = digest(target(targets, region), region)
            when {
                current == region.patchedSha1 -> false
                current == region.originalSha1 || (region.blob to current) in known -> true
                else -> throw IOException("${region.blob}: другая версия игры, ничего не изменено")
            }
        }
        todo.forEachIndexed { index, region ->
            val data = blobs[region.blob] ?: throw IOException("${region.blob}: нет в архиве")
            if (data.size.toLong() != region.length) throw IOException("${region.blob}: неверный размер")
            RandomAccessFile(target(targets, region), "rw").use { file ->
                file.seek(region.offset)
                file.write(data)
                file.fd.sync()
            }
            if (digest(target(targets, region), region) != region.patchedSha1) {
                throw IOException("${region.blob}: проверка записи не прошла")
            }
            onProgress((index + 1).toFloat() / todo.size)
        }
        return todo.size
    }

    companion object {
        const val BLOCK = 64L * 1024
        private val LINE = Regex("""\s+""")

        @Throws(IOException::class)
        fun open(zip: File): ObbPatchKit = ZipFile(zip).use { archive ->
            val entries = archive.entries().toList().filter { !it.isDirectory }
            fun payload(name: String) = entries.firstOrNull { it.name.endsWith("payload/$name") }
            val regionsEntry = payload("regions.txt") ?: throw IOException("в архиве нет payload/regions.txt")
            val regions = parseRegions(archive.getInputStream(regionsEntry).reader().readText())
            val known = payload("known.txt")
                ?.let { archive.getInputStream(it).reader().readText() }
                ?.let(::parseKnown)
                .orEmpty()
            val blobs = regions.associate { region ->
                val entry = payload("mod/${region.blob}") ?: throw IOException("в архиве нет mod/${region.blob}")
                region.blob to archive.getInputStream(entry).use { it.readBytes() }
            }
            ObbPatchKit(regions, known, blobs)
        }

        fun parseRegions(text: String): List<Region> = text.lines().filter { it.isNotBlank() }.map { line ->
            val parts = line.trim().split(LINE)
            if (parts.size != 6) throw IOException("плохая строка regions.txt: $line")
            Region(parts[0].toInt(), parts[1].toLong(), parts[2].toInt(), parts[3], parts[4], parts[5])
        }

        private fun parseKnown(text: String): Set<Pair<String, String>> =
            text.lines().filter { it.isNotBlank() }.map { it.trim().split(LINE) }
                .filter { it.size == 2 }
                .map { it[0] to it[1] }
                .toSet()

        /** True when every region of [regions] in [targets] already holds the patched bytes. */
        @Throws(IOException::class)
        fun isApplied(regions: List<Region>, targets: List<File>): Boolean =
            regions.all { digest(target(targets, it), it) == it.patchedSha1 }

        private fun target(targets: List<File>, region: Region): File =
            targets.getOrNull(region.file) ?: throw IOException("${region.blob}: нет OBB-файла №${region.file}")

        private fun digest(file: File, region: Region): String {
            if (!file.isFile) throw IOException("нет ${file.name}: установите игру и запустите её один раз")
            if (region.offset + region.length > file.length()) {
                throw IOException("${file.name} короче ожидаемого: другая версия игры")
            }
            val sha1 = MessageDigest.getInstance("SHA-1")
            RandomAccessFile(file, "r").use { input ->
                input.seek(region.offset)
                val buffer = ByteArray(BLOCK.toInt())
                repeat(region.blockCount) {
                    input.readFully(buffer)
                    sha1.update(buffer)
                }
            }
            return sha1.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
