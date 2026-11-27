package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset
import org.junit.Assert.assertEquals
import org.junit.Test

class Nfsu2AssetSelectorTest {

    private val assets = listOf(
        ReleaseAsset(
            name = "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--light.apk",
            downloadUrl = "https://example.invalid/light.apk",
            sizeBytes = 1,
        ),
        ReleaseAsset(
            name = "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--light-a720-fast-pgo.apk",
            downloadUrl = "https://example.invalid/fast.apk",
            sizeBytes = 1,
        ),
    )

    @Test
    fun `xiaomi 15t gets the A720 fast-pgo build`() {
        assertEquals(
            "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--light-a720-fast-pgo.apk",
            Nfsu2AssetSelector.select(assets, KnownDevice.XIAOMI_15T)?.name,
        )
    }

    @Test
    fun `poco pad stays on the safe generic build`() {
        assertEquals(
            "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--light.apk",
            Nfsu2AssetSelector.select(assets, KnownDevice.POCO_PAD)?.name,
        )
    }

    @Test
    fun `unknown device never gets the chip-specific build`() {
        assertEquals(
            "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--light.apk",
            Nfsu2AssetSelector.select(assets, KnownDevice.OTHER)?.name,
        )
    }

    @Test
    fun `xiaomi 15t falls back to light when no fast-pgo build is published`() {
        val lightOnly = assets.filterNot { it.name.contains("a720") }
        assertEquals(
            "NFSU2-AndroidEvolved-1.0.45-arm64-v8a--light.apk",
            Nfsu2AssetSelector.select(lightOnly, KnownDevice.XIAOMI_15T)?.name,
        )
    }
}
