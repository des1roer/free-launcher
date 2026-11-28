package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CortexA720FastAssetSelectorTest {

    private val selector = CortexA720FastAssetSelector(requiredSubstrings = listOf("arm64-v8a"))

    private val light = ReleaseAsset(
        name = "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--light.apk",
        downloadUrl = "https://example.invalid/light.apk",
        sizeBytes = 1,
    )

    private val fast = ReleaseAsset(
        name = "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--light-a720-fast-pgo.apk",
        downloadUrl = "https://example.invalid/fast.apk",
        sizeBytes = 1,
    )

    private val assets = listOf(light, fast)

    @Test
    fun `xiaomi 15t gets the A720 fast build`() {
        assertEquals(fast.name, selector.select(assets, KnownDevice.XIAOMI_15T)?.name)
    }

    @Test
    fun `poco pad stays on the safe generic build`() {
        assertEquals(light.name, selector.select(assets, KnownDevice.POCO_PAD)?.name)
    }

    @Test
    fun `unknown device never gets the chip-specific build`() {
        assertEquals(light.name, selector.select(assets, KnownDevice.OTHER)?.name)
    }

    @Test
    fun `xiaomi 15t falls back to light when no fast build is published`() {
        assertEquals(light.name, selector.select(listOf(light), KnownDevice.XIAOMI_15T)?.name)
    }

    @Test
    fun `assets for another abi are never selected`() {
        val armeabi = ReleaseAsset(
            name = "NFSU2-AndroidEvolved-1.0.45-armeabi-v7a--light.apk",
            downloadUrl = "https://example.invalid/v7a.apk",
            sizeBytes = 1,
        )
        assertNull(selector.select(listOf(armeabi), KnownDevice.POCO_PAD))
    }

    @Test
    fun `non-apk assets are ignored`() {
        val obb = ReleaseAsset(
            name = "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--light.apk.sha256",
            downloadUrl = "https://example.invalid/sum",
            sizeBytes = 1,
        )
        assertNull(selector.select(listOf(obb), KnownDevice.XIAOMI_15T))
    }

    @Test
    fun `embedded build wins on every device`() {
        val embedded = ReleaseAsset(
            name = "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--embedded.apk",
            downloadUrl = "https://example.invalid/embedded.apk",
            sizeBytes = 1,
        )
        val withEmbedded = listOf(light, fast, embedded)
        val names = KnownDevice.entries.map { selector.select(withEmbedded, it)?.name }
        assertEquals(listOf(embedded.name, embedded.name, embedded.name), names)
    }

    @Test
    fun `archived game build too big for github wins over light on every device`() {
        val archived = ReleaseAsset(
            name = "NFSMWPC-AndroidEvolved-0.1.17-arm64-v8a.apk.7z",
            downloadUrl = "https://example.invalid/mw.7z",
            sizeBytes = 1,
        )
        val names = KnownDevice.entries.map { selector.select(listOf(light, fast, archived), it)?.name }
        assertEquals(listOf(archived.name, archived.name, archived.name), names)
    }

    @Test
    fun `embedded apk is preferred over an archived one`() {
        val embedded = ReleaseAsset("NFSU2-AndroidEvolved-1.0.45-arm64-v8a--embedded.apk", "https://example.invalid/e.apk", 1)
        val archived = ReleaseAsset("NFSU2-AndroidEvolved-1.0.45-arm64-v8a.apk.7z", "https://example.invalid/a.7z", 1)
        assertEquals(embedded.name, selector.select(listOf(archived, light, embedded), KnownDevice.POCO_PAD)?.name)
    }

    @Test
    fun `archive for another abi or a fast build is never selected`() {
        val otherAbi = ReleaseAsset("NFSMWPC-AndroidEvolved-0.1.17-armeabi-v7a.apk.7z", "https://example.invalid/v7.7z", 1)
        val fastArchive = ReleaseAsset("NFSMWPC-AndroidEvolved-0.1.17-arm64-v8a-a720-fast.apk.7z", "https://example.invalid/f.7z", 1)
        assertEquals(light.name, selector.select(listOf(otherAbi, fastArchive, light), KnownDevice.POCO_PAD)?.name)
    }

    @Test
    fun `nfsu1 embedded build without an abi token is selected`() {
        val nfsu1 = CortexA720FastAssetSelector()
        val nfsu1Assets = listOf(
            ReleaseAsset("NFSU1-light.apk", "https://example.invalid/l.apk", 1),
            ReleaseAsset("NFSU1-light-a720-fast.apk", "https://example.invalid/f.apk", 1),
            ReleaseAsset("NFSU1-embedded.apk", "https://example.invalid/e.apk", 1),
        )
        assertEquals("NFSU1-embedded.apk", nfsu1.select(nfsu1Assets, KnownDevice.POCO_PAD)?.name)
    }

    @Test
    fun `nfsu1 names without an abi token still resolve`() {
        val nfsu1 = CortexA720FastAssetSelector()
        val nfsu1Light = ReleaseAsset(
            name = "NFSU1-AndroidEvolved-1.0.3--light.apk",
            downloadUrl = "https://example.invalid/nfsu1-light.apk",
            sizeBytes = 1,
        )
        val nfsu1Fast = ReleaseAsset(
            name = "NFSU1-AndroidEvolved-1.0.3--light-a720-fast.apk",
            downloadUrl = "https://example.invalid/nfsu1-fast.apk",
            sizeBytes = 1,
        )
        val nfsu1Assets = listOf(nfsu1Light, nfsu1Fast)
        assertEquals(nfsu1Fast.name, nfsu1.select(nfsu1Assets, KnownDevice.XIAOMI_15T)?.name)
        assertEquals(nfsu1Light.name, nfsu1.select(nfsu1Assets, KnownDevice.POCO_PAD)?.name)
        assertEquals(nfsu1Light.name, nfsu1.select(nfsu1Assets, KnownDevice.OTHER)?.name)
    }
}
