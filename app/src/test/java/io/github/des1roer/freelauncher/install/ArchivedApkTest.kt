package io.github.des1roer.freelauncher.install

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.zip.CRC32
import kotlin.random.Random
import org.apache.commons.compress.archivers.sevenz.SevenZMethod
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipArchiveOutputStream
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchivedApkTest {

    private val dir: File = Files.createTempDirectory("archived-apk").toFile()

    @After
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun sevenZip(name: String, vararg entries: Pair<String, ByteArray>): File {
        val archive = File(dir, name)
        SevenZOutputFile(archive).use { out ->
            out.setContentCompression(SevenZMethod.LZMA2)
            for ((entryName, bytes) in entries) {
                val source = File(dir, entryName).apply { parentFile!!.mkdirs(); writeBytes(bytes) }
                out.putArchiveEntry(out.createArchiveEntry(source, entryName))
                out.write(bytes)
                out.closeArchiveEntry()
            }
        }
        return archive
    }

    private fun storedZip(vararg entries: Pair<String, ByteArray>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipArchiveOutputStream(bytes).use { zip ->
            zip.setMethod(ZipArchiveOutputStream.STORED)
            for ((entryName, content) in entries) {
                val entry = ZipArchiveEntry(entryName).apply {
                    size = content.size.toLong()
                    crc = CRC32().apply { update(content) }.value
                }
                zip.putArchiveEntry(entry)
                zip.write(content)
                zip.closeArchiveEntry()
            }
        }
        return bytes.toByteArray()
    }

    private fun collect(apk: ArchivedApk, onProgress: (Long, Long) -> Unit = { _, _ -> }): Map<String, ByteArray> {
        val written = linkedMapOf<String, ByteArray>()
        apk.forEachApk(onProgress) { name, size, input ->
            val bytes = input.readBytes()
            assertEquals(size, bytes.size.toLong())
            written[name] = bytes
        }
        return written
    }

    @Test
    fun `streams the apk out of an lzma2 archive byte for byte`() {
        val apk = Random(42).nextBytes(3 * 1024 * 1024 + 17)
        val archive = sevenZip("game.apk.7z", "readme.txt" to "hi".toByteArray(), "NFSMWPC-arm64-v8a.apk" to apk)

        var lastProgress = 0L
        val written = ArchivedApk.open(archive).use {
            assertEquals("NFSMWPC-arm64-v8a.apk", it.name)
            assertEquals(apk.size.toLong(), it.size)
            assertFalse(it.isSplitSet)
            collect(it) { read, total ->
                assertTrue(read in lastProgress..total)
                lastProgress = read
            }
        }

        assertEquals(listOf("apk"), written.keys.toList())
        assertArrayEquals(apk, written.getValue("apk"))
        assertEquals(apk.size.toLong(), lastProgress)
    }

    @Test
    fun `streams the apk out of an archive split into volumes`() {
        val apk = Random(7).nextBytes(2 * 1024 * 1024 + 5)
        val bytes = sevenZip("whole.7z", "IcewindDaleEE.apk" to apk).readBytes()
        val cut = bytes.size / 2
        val volumes = listOf(
            File(dir, "game.7z.001").apply { writeBytes(bytes.copyOfRange(0, cut)) },
            File(dir, "game.7z.002").apply { writeBytes(bytes.copyOfRange(cut, bytes.size)) },
        )

        val written = ArchivedApk.open(volumes).use {
            assertEquals("IcewindDaleEE.apk", it.name)
            collect(it)
        }

        assertArrayEquals(apk, written.getValue("apk"))
    }

    @Test
    fun `streams every split of an apks set split into volumes`() {
        val random = Random(3)
        val base = random.nextBytes(1024 * 1024 + 11)
        val content00 = random.nextBytes(2 * 1024 * 1024 + 3)
        val content01 = random.nextBytes(512 * 1024)
        val apks = storedZip(
            "base.apk" to base,
            "toc.pb" to "toc".toByteArray(),
            "apkvision_content_00.apk" to content00,
            "apkvision_content_01.apk" to content01,
        )
        val bytes = sevenZip("whole.7z", "40990-Civilization-VI-v1-2-5.apks" to apks).readBytes()
        val cut = bytes.size / 3
        val volumes = listOf(
            File(dir, "civ.apks.7z.001").apply { writeBytes(bytes.copyOfRange(0, cut)) },
            File(dir, "civ.apks.7z.002").apply { writeBytes(bytes.copyOfRange(cut, 2 * cut)) },
            File(dir, "civ.apks.7z.003").apply { writeBytes(bytes.copyOfRange(2 * cut, bytes.size)) },
        )

        var lastProgress = 0L
        val written = ArchivedApk.open(volumes).use {
            assertEquals("40990-Civilization-VI-v1-2-5.apks", it.name)
            assertTrue(it.isSplitSet)
            collect(it) { read, total ->
                assertTrue(read in lastProgress..total)
                lastProgress = read
            }
        }

        assertEquals(listOf("base", "apkvision_content_00", "apkvision_content_01"), written.keys.toList())
        assertArrayEquals(base, written.getValue("base"))
        assertArrayEquals(content00, written.getValue("apkvision_content_00"))
        assertArrayEquals(content01, written.getValue("apkvision_content_01"))
        assertTrue(lastProgress > 0)
    }

    @Test(expected = IOException::class)
    fun `apks set without an apk is rejected`() {
        val apks = storedZip("toc.pb" to "toc".toByteArray())
        ArchivedApk.open(sevenZip("empty.apks.7z", "empty.apks" to apks)).use { collect(it) }
    }

    @Test(expected = IOException::class)
    fun `archive without an apk is rejected`() {
        ArchivedApk.open(sevenZip("data.7z", "readme.txt" to "no apk here".toByteArray()))
    }

    @Test
    fun `only 7z assets are treated as archives`() {
        assertTrue(ArchivedApk.isArchive(File("NFSMWPC-AndroidEvolved-0.1.17-arm64-v8a.apk.7z")))
        assertTrue(ArchivedApk.isArchive(File("IcewindDaleEE_2.6.6.13_gold.7z.001")))
        assertFalse(ArchivedApk.isArchive(File("IcewindDaleEE_2.6.6.13_gold.7z.002")))
        assertFalse(ArchivedApk.isArchive(File("NFSU1-embedded.apk")))
    }
}
