package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset

/** Picks the one release asset to install for a given device, or null if none is safe to use. */
sealed interface AssetSelector {
    fun select(assets: List<ReleaseAsset>, device: KnownDevice): ReleaseAsset?
}

/**
 * Covers vcmi / OpenMW / DevilutionX: one ABI target in practice, device-independent
 * choice. Filters to candidates containing every string in [mustContainAll] (e.g.
 * "arm64-v8a"), then returns the first candidate matching, in order, one of
 * [preferredSubstrings] (e.g. prefer a bundled-game-data build over a plain one),
 * falling back to the first remaining candidate if none of the preferences match.
 */
data class PreferredNameAssetSelector(
    val mustContainAll: List<String> = emptyList(),
    val preferredSubstrings: List<String> = emptyList(),
) : AssetSelector {
    override fun select(assets: List<ReleaseAsset>, device: KnownDevice): ReleaseAsset? {
        val candidates = assets.filter { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                mustContainAll.all { asset.name.contains(it, ignoreCase = true) }
        }
        if (candidates.isEmpty()) return null
        for (preferred in preferredSubstrings) {
            candidates.firstOrNull { it.name.contains(preferred, ignoreCase = true) }?.let { return it }
        }
        return candidates.first()
    }
}

/**
 * nfsu2-recompiled's bespoke, CPU-conditional dual-variant logic. The "...-a720-fast-pgo.apk"
 * build is only validated for Cortex-A720/A725 cores on the MediaTek Dimensity 8400
 * (Xiaomi 15T); upstream release notes warn it is slower or crashes at launch on other
 * chips. This selector hands it out only for the exact device it was built for, never as
 * a "probably fine" fallback.
 */
object Nfsu2AssetSelector : AssetSelector {
    override fun select(assets: List<ReleaseAsset>, device: KnownDevice): ReleaseAsset? {
        val arm64 = assets.filter {
            it.name.contains("arm64-v8a", ignoreCase = true) && it.name.endsWith(".apk", ignoreCase = true)
        }
        val light = arm64.firstOrNull {
            it.name.contains("light", ignoreCase = true) && !it.name.contains("a720", ignoreCase = true)
        }
        val a720Fast = arm64.firstOrNull {
            it.name.contains("a720", ignoreCase = true) && it.name.contains("pgo", ignoreCase = true)
        }
        return when (device) {
            KnownDevice.XIAOMI_15T -> a720Fast ?: light
            KnownDevice.POCO_PAD -> light
            KnownDevice.OTHER -> light
        }
    }
}
