package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SplitArchiveTest {

    private fun asset(name: String) = ReleaseAsset(name, "https://example.invalid/$name", 1)

    private val first = asset("IcewindDaleEE_2.6.6.13_gold.7z.001")
    private val second = asset("IcewindDaleEE_2.6.6.13_gold.7z.002")

    @Test
    fun `selector takes the first volume whatever the release order`() {
        val assets = listOf(second, asset("notes.txt"), first)
        assertEquals(first, SplitArchiveAssetSelector.select(assets, KnownDevice.POCO_PAD))
    }

    @Test
    fun `selector ignores releases without a split archive`() {
        assertNull(SplitArchiveAssetSelector.select(listOf(asset("game.apk"), asset("game.apk.7z")), KnownDevice.OTHER))
    }

    @Test
    fun `volumes are collected in order`() {
        val third = asset("IcewindDaleEE_2.6.6.13_gold.7z.003")
        val assets = listOf(third, second, asset("other.7z.002"), first)
        assertEquals(listOf(first, second, third), SplitArchive.volumes(first, assets))
    }

    @Test
    fun `volumes stop at the first gap`() {
        val fourth = asset("IcewindDaleEE_2.6.6.13_gold.7z.004")
        assertEquals(listOf(first, second), SplitArchive.volumes(first, listOf(first, second, fourth)))
    }

    @Test
    fun `a plain asset is its own only volume`() {
        val apk = asset("NFSU1-embedded.apk")
        assertEquals(listOf(apk), SplitArchive.volumes(apk, listOf(apk, first, second)))
    }
}
