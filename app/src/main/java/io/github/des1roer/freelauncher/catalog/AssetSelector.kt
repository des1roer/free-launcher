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
 * Shared logic for the "NFS recompiled" family (nfsu1-recompiled, nfsu2-recompiled,
 * nfsmwpc-recompiled): each ships a safe generic build plus an opt-in build compiled
 * specifically for Cortex-A720/A725 cores (`-mcpu=cortex-a720`, fixed guest-memory base),
 * which upstream release notes warn is slower or crashes at launch on any other chip.
 * That build is only validated against the MediaTek Dimensity 8400 in this user's
 * Xiaomi 15T - it is never offered as a "probably fine" fallback for any other device,
 * known or not.
 *
 * A portable build with the game files inside wins over both on every device: the light
 * builds are unplayable until the user copies the PC game over by hand. It is either an
 * APK named with [embeddedMarker] or, when it outgrows GitHub's 2 GiB asset limit (NFS MW),
 * the same APK packed as `.apk.7z`, which the installer unpacks.
 *
 * [requiredSubstrings] handles the fact that these three forks don't all encode the ABI
 * in the filename the same way (nfsu2/nfsmwpc do, e.g. "arm64-v8a"; nfsu1 doesn't, so pass
 * an empty list there).
 */
data class CortexA720FastAssetSelector(
    private val requiredSubstrings: List<String> = emptyList(),
    private val fastMarker: String = "a720-fast",
    private val safeMarker: String = "light",
    private val embeddedMarker: String = "embedded",
    private val archivedApkSuffix: String = ".apk.7z",
) : AssetSelector {
    override fun select(assets: List<ReleaseAsset>, device: KnownDevice): ReleaseAsset? {
        val portable = assets.filter { asset ->
            requiredSubstrings.all { asset.name.contains(it, ignoreCase = true) } &&
                !asset.name.contains(fastMarker, ignoreCase = true)
        }
        portable.firstOrNull {
            it.name.endsWith(".apk", ignoreCase = true) && it.name.contains(embeddedMarker, ignoreCase = true)
        }?.let { return it }
        portable.firstOrNull { it.name.endsWith(archivedApkSuffix, ignoreCase = true) }?.let { return it }

        val candidates = assets.filter { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                requiredSubstrings.all { asset.name.contains(it, ignoreCase = true) }
        }
        val safe = candidates.firstOrNull {
            it.name.contains(safeMarker, ignoreCase = true) && !it.name.contains(fastMarker, ignoreCase = true)
        }
        val fast = candidates.firstOrNull { it.name.contains(fastMarker, ignoreCase = true) }
        return when (device) {
            KnownDevice.XIAOMI_15T -> fast ?: safe
            KnownDevice.POCO_PAD -> safe
            KnownDevice.OTHER -> safe
        }
    }
}

/** For an `obbPatch` game: the release's `.zip` patch kit. */
data object PatchKitAssetSelector : AssetSelector {
    override fun select(assets: List<ReleaseAsset>, device: KnownDevice): ReleaseAsset? =
        assets.firstOrNull { it.name.endsWith(".zip", ignoreCase = true) }
}

/**
 * Default for catalog games: installs whatever the release ships - an `.apk`, an APK packed as
 * `.7z`, or a 7z split into `.7z.001`, `.7z.002`, ... volumes (the rest are found by
 * [SplitArchive.volumes]). A match of [prefer] wins, then archives (they usually carry the game
 * data that doesn't fit in a plain APK), then an arm64 build; other ABIs are never picked.
 */
data class AutoAssetSelector(
    val mustContain: List<String> = emptyList(),
    val prefer: List<String> = emptyList(),
) : AssetSelector {
    override fun select(assets: List<ReleaseAsset>, device: KnownDevice): ReleaseAsset? {
        val candidates = assets.filter { asset ->
            installable(asset.name) &&
                mustContain.all { asset.name.contains(it, ignoreCase = true) } &&
                FOREIGN_ABIS.none { asset.name.contains(it, ignoreCase = true) }
        }
        for (preferred in prefer) {
            candidates.firstOrNull { it.name.contains(preferred, ignoreCase = true) }?.let { return it }
        }
        return candidates.sortedWith(
            compareBy<ReleaseAsset> { if (it.name.endsWith(".apk", ignoreCase = true)) 1 else 0 }
                .thenBy { if (it.name.contains("arm64", ignoreCase = true)) 0 else 1 },
        ).firstOrNull()
    }

    private fun installable(name: String): Boolean =
        name.endsWith(".apk", ignoreCase = true) ||
            name.endsWith(".7z", ignoreCase = true) ||
            SplitArchive.isFirstVolume(name)

    private companion object {
        val FOREIGN_ABIS = listOf("armeabi-v7a", "x86")
    }
}
