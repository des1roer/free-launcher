package io.github.des1roer.freelauncher.catalog

/**
 * The curated set of games this launcher knows about. Adding a new one is one entry here
 * plus, if its release naming needs bespoke logic (see [CortexA720FastAssetSelector]), one
 * new [AssetSelector] - no other code changes.
 */
object Catalog {
    val entries: List<CatalogEntry> = listOf(
        CatalogEntry(
            id = "vcmi",
            displayName = "VCMI (Герои Меча и Магии III)",
            githubRepo = "vcmi",
            packageId = "is.xyz.vcmi",
            assetSelector = PreferredNameAssetSelector(
                mustContainAll = listOf("arm64-v8a"),
                preferredSubstrings = listOf("bundled-h3data"),
            ),
        ),
        CatalogEntry(
            id = "nfsu2",
            displayName = "Need for Speed Underground 2",
            githubRepo = "nfsu2-recompiled",
            packageId = "com.nfsu2.androidevolved",
            sharedDataDirs = listOf("nfsu2"),
            assetSelector = CortexA720FastAssetSelector(requiredSubstrings = listOf("arm64-v8a")),
        ),
        CatalogEntry(
            id = "nfsu1",
            displayName = "Need for Speed Underground",
            githubRepo = "nfsu1-recompiled",
            packageId = "com.nfsu1.androidevolved",
            sharedDataDirs = listOf("nfsu1"),
            // This fork's release filenames don't encode the ABI (e.g. "NFSU1-light.apk"),
            // unlike nfsu2/nfsmwpc - only one ABI (arm64-v8a) is built at all, per its
            // build.gradle abiFilters, so no ABI substring filter is needed or possible.
            assetSelector = CortexA720FastAssetSelector(),
        ),
        CatalogEntry(
            id = "nfsmwpc",
            displayName = "Need for Speed Most Wanted (2005)",
            githubRepo = "nfsmwpc-recompiled",
            packageId = "com.nfsmw.androidevolved",
            sharedDataDirs = listOf("nfsmw"),
            assetSelector = CortexA720FastAssetSelector(requiredSubstrings = listOf("arm64-v8a")),
        ),
        CatalogEntry(
            id = "openmw",
            displayName = "OpenMW (Morrowind)",
            githubRepo = "OpenMW-Android",
            packageId = "com.ast.openmw",
            sharedDataDirs = listOf("omw"),
            assetSelector = PreferredNameAssetSelector(
                mustContainAll = listOf("release"),
                preferredSubstrings = listOf("morrowind"),
            ),
        ),
        CatalogEntry(
            id = "devilutionx",
            displayName = "DevilutionX (Diablo)",
            githubRepo = "DevilutionX",
            packageId = "org.diasurgical.devilutionx",
            assetSelector = PreferredNameAssetSelector(
                mustContainAll = listOf("arm64"),
            ),
        ),
        CatalogEntry(
            id = "iwdee",
            displayName = "Icewind Dale: Enhanced Edition",
            githubRepo = "iwd-gold",
            packageId = "com.beamdog.icewinddale",
            assetSelector = SplitArchiveAssetSelector,
        ),
    )
}
