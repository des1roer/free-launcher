package io.github.des1roer.freelauncher.install

import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ObbPatchKitTest {

    private val dir: File = Files.createTempDirectory("obb-patch").toFile()
    private val block = ObbPatchKit.BLOCK.toInt()
    private val random = Random(11)

    private val main = random.nextBytes(6 * block)
    private val patch = random.nextBytes(4 * block)
    private val mainMod = random.nextBytes(2 * block)
    private val patchMod = random.nextBytes(block)
    private val patchOld = random.nextBytes(block)

    @After
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun sha1(bytes: ByteArray) = MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun slice(bytes: ByteArray, startBlock: Int, count: Int) =
        bytes.copyOfRange(startBlock * block, (startBlock + count) * block)

    private fun kit(): File {
        val regions = """
            0 3 2 ${sha1(slice(main, 3, 2))} ${sha1(mainMod)} r00_f0.bin
            1 1 1 ${sha1(slice(patch, 1, 1))} ${sha1(patchMod)} r01_f1.bin
        """.trimIndent()
        val known = "r01_f1.bin ${sha1(patchOld)}\n"
        val zip = File(dir, "kit.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            for ((name, bytes) in listOf(
                "kit/README.txt" to "readme".toByteArray(),
                "kit/payload/regions.txt" to (regions + "\n").toByteArray(),
                "kit/payload/known.txt" to known.toByteArray(),
                "kit/payload/mod/r00_f0.bin" to mainMod,
                "kit/payload/mod/r01_f1.bin" to patchMod,
                "kit/payload/orig/r00_f0.bin" to slice(main, 3, 2),
            )) {
                out.putNextEntry(ZipEntry(name))
                out.write(bytes)
                out.closeEntry()
            }
        }
        return zip
    }

    private fun obbs(mainBytes: ByteArray = main, patchBytes: ByteArray = patch): List<File> = listOf(
        File(dir, "main.obb").apply { writeBytes(mainBytes) },
        File(dir, "patch.obb").apply { writeBytes(patchBytes) },
    )

    private fun expectedMain() = main.copyOf().also { mainMod.copyInto(it, 3 * block) }

    private fun expectedPatch() = patch.copyOf().also { patchMod.copyInto(it, block) }

    @Test
    fun `patches the original obb files in place without changing their size`() {
        val targets = obbs()
        val kit = ObbPatchKit.open(kit())
        var lastProgress = 0f

        assertFalse(ObbPatchKit.isApplied(kit.regions, targets))
        assertEquals(2, kit.apply(targets) { lastProgress = it })

        assertArrayEquals(expectedMain(), targets[0].readBytes())
        assertArrayEquals(expectedPatch(), targets[1].readBytes())
        assertEquals(1f, lastProgress)
        assertTrue(ObbPatchKit.isApplied(kit.regions, targets))
    }

    @Test
    fun `a second run changes nothing`() {
        val targets = obbs()
        val kit = ObbPatchKit.open(kit())
        kit.apply(targets)

        assertEquals(0, kit.apply(targets))
        assertArrayEquals(expectedMain(), targets[0].readBytes())
    }

    @Test
    fun `regions written by an older kit are upgraded`() {
        val old = patch.copyOf().also { patchOld.copyInto(it, block) }
        val targets = obbs(patchBytes = old)

        assertEquals(2, ObbPatchKit.open(kit()).apply(targets))

        assertArrayEquals(expectedPatch(), targets[1].readBytes())
    }

    @Test
    fun `a different game version is left untouched`() {
        val foreignPatch = patch.copyOf().also { random.nextBytes(block).copyInto(it, block) }
        val targets = obbs(patchBytes = foreignPatch)

        try {
            ObbPatchKit.open(kit()).apply(targets)
            fail("expected IOException")
        } catch (e: IOException) {
            assertTrue(e.message!!.contains("другая версия"))
        }

        assertArrayEquals(main, targets[0].readBytes())
        assertArrayEquals(foreignPatch, targets[1].readBytes())
    }

    @Test(expected = IOException::class)
    fun `missing obb files are reported`() {
        ObbPatchKit.open(kit()).apply(listOf(File(dir, "absent-main.obb"), File(dir, "absent-patch.obb")))
    }

    @Test(expected = IOException::class)
    fun `a truncated obb is not extended`() {
        ObbPatchKit.open(kit()).apply(obbs(mainBytes = main.copyOf(4 * block)))
    }

    @Test(expected = IOException::class)
    fun `a zip without regions is rejected`() {
        val zip = File(dir, "empty.zip")
        ZipOutputStream(zip.outputStream()).use { out ->
            out.putNextEntry(ZipEntry("README.txt"))
            out.write("x".toByteArray())
            out.closeEntry()
        }
        ObbPatchKit.open(zip)
    }
}
