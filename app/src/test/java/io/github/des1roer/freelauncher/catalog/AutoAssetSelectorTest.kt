package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoAssetSelectorTest {

    private fun asset(name: String) = ReleaseAsset(name, "https://example.invalid/$name", 1)

    private fun pick(vararg names: String, selector: AutoAssetSelector = AutoAssetSelector()) =
        selector.select(names.map(::asset), KnownDevice.OTHER)?.name

    @Test
    fun `takes the single apk`() {
        assertEquals("game.apk", pick("game.apk", "game.apk.sha256", "source.zip"))
    }

    @Test
    fun `takes a packed apk`() {
        assertEquals("game.apk.7z", pick("game.apk.7z"))
    }

    @Test
    fun `takes the first volume of a split archive whatever the release order`() {
        assertEquals("Game_1.0.7z.001", pick("Game_1.0.7z.002", "notes.txt", "Game_1.0.7z.001"))
    }

    @Test
    fun `takes the first volume of a packed apks set`() {
        assertEquals(
            "40990-Civilization-VI-v1-2-5.apks.7z.001",
            pick(
                "40990-Civilization-VI-v1-2-5.apks.7z.003",
                "40990-Civilization-VI-v1-2-5.apks.7z.001",
                "40990-Civilization-VI-v1-2-5.apks.7z.002",
            ),
        )
    }

    @Test
    fun `an archive beats a plain apk`() {
        assertEquals("game-full.7z.001", pick("game-light.apk", "game-full.7z.001", "game-full.7z.002"))
    }

    @Test
    fun `arm64 beats other builds and foreign abis are never picked`() {
        assertEquals("game-arm64-v8a.apk", pick("game-armeabi-v7a.apk", "game-universal.apk", "game-arm64-v8a.apk"))
        assertNull(pick("game-armeabi-v7a.apk", "game-x86_64.apk"))
    }

    @Test
    fun `preference and filters from the catalog win`() {
        val selector = AutoAssetSelector(mustContain = listOf("release"), prefer = listOf("with-data"))
        assertEquals("release-with-data.apk", pick("debug.7z", "release.apk", "release-with-data.apk", selector = selector))
    }
}
