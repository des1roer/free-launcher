package io.github.des1roer.freelauncher.install

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlin.random.Random
import org.apache.commons.compress.archivers.sevenz.SevenZMethod
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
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

    @Test
    fun `streams the apk out of an lzma2 archive byte for byte`() {
        val apk = Random(42).nextBytes(3 * 1024 * 1024 + 17)
        val archive = sevenZip("game.apk.7z", "readme.txt" to "hi".toByteArray(), "NFSMWPC-arm64-v8a.apk" to apk)

        val out = ByteArrayOutputStream()
        var lastProgress = 0L
        ArchivedApk.open(archive).use {
            assertEquals("NFSMWPC-arm64-v8a.apk", it.name)
            assertEquals(apk.size.toLong(), it.size)
            it.copyTo(out) { written, total ->
                assertTrue(written in lastProgress..total)
                lastProgress = written
            }
        }

        assertArrayEquals(apk, out.toByteArray())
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

        val out = ByteArrayOutputStream()
        ArchivedApk.open(volumes).use {
            assertEquals("IcewindDaleEE.apk", it.name)
            it.copyTo(out) { _, _ -> }
        }

        assertArrayEquals(apk, out.toByteArray())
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
