package io.github.des1roer.freelauncher.catalog

/**
 * The curated set of games this launcher knows about. Adding a new one is one entry here
 * plus, if its release naming needs bespoke logic (see [Nfsu2AssetSelector]), one new
 * [AssetSelector] - no other code changes.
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
            assetSelector = Nfsu2AssetSelector,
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
    )
}
