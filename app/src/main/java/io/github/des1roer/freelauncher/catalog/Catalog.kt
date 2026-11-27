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
            assetSelector = CortexA720FastAssetSelector(requiredSubstrings = listOf("arm64-v8a")),
        ),
        CatalogEntry(
            id = "nfsu1",
            displayName = "Need for Speed Underground",
            githubRepo = "nfsu1-recompiled",
            packageId = "com.nfsu1.androidevolved",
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
            assetSelector = CortexA720FastAssetSelector(requiredSubstrings = listOf("arm64-v8a")),
        ),
        CatalogEntry(
            id = "openmw",
            displayName = "OpenMW (Morrowind)",
            githubRepo = "OpenMW-Android",
            packageId = "com.ast.openmw",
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
            id = "fallout2ce",
            displayName = "Fallout 2 (Community Edition)",
            githubRepo = "fallout2-ce",
            packageId = "com.des1roer.fallout2ce",
            // Single arm64-v8a release asset, no ABI/CPU token in the filename at all
            // (e.g. "fallout2-ce-1.3.0-des1roer.1-pocopad-ru1c.apk") - no filter needed.
            assetSelector = PreferredNameAssetSelector(),
        ),
    )
}
