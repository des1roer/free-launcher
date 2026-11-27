package io.github.des1roer.freelauncher.catalog

data class CatalogEntry(
    val id: String,
    val displayName: String,
    val githubOwner: String = "des1roer",
    val githubRepo: String,
    val packageId: String,
    val assetSelector: AssetSelector,
)
