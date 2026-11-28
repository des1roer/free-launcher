package io.github.des1roer.freelauncher.install

import io.github.des1roer.freelauncher.catalog.Catalog
import io.github.des1roer.freelauncher.catalog.CatalogEntry
import io.github.des1roer.freelauncher.catalog.PreferredNameAssetSelector
import java.io.File
import java.nio.file.Files
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameDataStoreTest {

    private val root: File = Files.createTempDirectory("shared-storage").toFile()
    private val store = GameDataStore(root)
    private val entry = CatalogEntry(
        id = "nfsu1",
        displayName = "NFSU1",
        githubRepo = "nfsu1-recompiled",
        packageId = "com.nfsu1.androidevolved",
        assetSelector = PreferredNameAssetSelector(),
        sharedDataDirs = listOf("nfsu1"),
    )

    @After
    fun cleanUp() {
        root.deleteRecursively()
    }

    private fun file(path: String, bytes: Int): File =
        File(root, path).apply { parentFile!!.mkdirs(); writeBytes(ByteArray(bytes)) }

    @Test
    fun `catalog data folders are plain names directly under shared storage`() {
        val names = Catalog.entries.flatMap { it.sharedDataDirs }
        assertTrue(names.isNotEmpty())
        names.forEach { assertTrue(it, Regex("[A-Za-z0-9_-]+").matches(it)) }
    }

    @Test
    fun `measures every file inside the game folder`() {
        file("nfsu1/Speed.exe", 300)
        file("nfsu1/CARS/350Z/GEOMETRY.BIN", 700)
        val dirs = store.existing(entry)
        assertEquals(1, dirs.size)
        assertEquals(1000L, dirs.single().bytes)
        assertTrue(store.hasData(entry))
    }

    @Test
    fun `missing folder is neither listed nor an error`() {
        assertTrue(store.existing(entry).isEmpty())
        assertFalse(store.hasData(entry))
        assertTrue(store.delete(entry).isEmpty())
    }

    @Test
    fun `delete removes only the game folder`() {
        file("nfsu1/Speed.exe", 10)
        file("nfsu1/CARS/a.bin", 10)
        val neighbour = file("nfsu2/Speed.exe", 10)
        val photo = file("DCIM/photo.jpg", 10)

        assertTrue(store.delete(entry).isEmpty())

        assertFalse(File(root, "nfsu1").exists())
        assertTrue(neighbour.exists())
        assertTrue(photo.exists())
        assertFalse(store.hasData(entry))
    }
}
