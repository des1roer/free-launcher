package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreferredNameAssetSelectorTest {

    private fun asset(name: String) = ReleaseAsset(
        name = name,
        downloadUrl = "https://example.invalid/$name",
        sizeBytes = 1,
    )

    @Test
    fun `preference order wins over release order`() {
        val selector = PreferredNameAssetSelector(
            mustContainAll = listOf("arm64"),
            preferredSubstrings = listOf("with-data", "plain"),
        )
        val assets = listOf(asset("app-arm64-plain.apk"), asset("app-arm64-with-data.apk"))
        assertEquals("app-arm64-with-data.apk", selector.select(assets, KnownDevice.OTHER)?.name)
    }

    @Test
    fun `falls back to the first candidate when no preference matches`() {
        val selector = PreferredNameAssetSelector(
            mustContainAll = listOf("arm64"),
            preferredSubstrings = listOf("with-data"),
        )
        val assets = listOf(asset("app-arm64-plain.apk"), asset("app-arm64-other.apk"))
        assertEquals("app-arm64-plain.apk", selector.select(assets, KnownDevice.OTHER)?.name)
    }

    @Test
    fun `unfiltered selector takes the single published apk`() {
        val selector = PreferredNameAssetSelector()
        val assets = listOf(
            asset("fallout2-ce-1.3.0-des1roer.1-pocopad-ru1c.apk.sha256"),
            asset("fallout2-ce-1.3.0-des1roer.1-pocopad-ru1c.apk"),
        )
        assertEquals(
            "fallout2-ce-1.3.0-des1roer.1-pocopad-ru1c.apk",
            selector.select(assets, KnownDevice.POCO_PAD)?.name,
        )
    }

    @Test
    fun `returns null when the abi filter matches nothing`() {
        val selector = PreferredNameAssetSelector(mustContainAll = listOf("arm64"))
        assertNull(selector.select(listOf(asset("app-x86_64.apk")), KnownDevice.OTHER))
    }

    @Test
    fun `device never changes the outcome`() {
        val selector = PreferredNameAssetSelector(mustContainAll = listOf("arm64"))
        val assets = listOf(asset("app-arm64.apk"))
        val names = KnownDevice.entries.map { selector.select(assets, it)?.name }
        assertEquals(listOf("app-arm64.apk", "app-arm64.apk", "app-arm64.apk"), names)
    }
}
