package io.github.des1roer.freelauncher.catalog

data class CatalogEntry(
    val id: String,
    val displayName: String,
    val githubOwner: String = "des1roer",
    val githubRepo: String,
    val packageId: String,
    val assetSelector: AssetSelector,
    /** Folders the game keeps in the root of shared storage, which outlive its uninstall. */
    val sharedDataDirs: List<String> = emptyList(),
    /** Set for a release that patches the OBB files of an already installed game instead of shipping an APK. */
    val obbPatch: ObbPatchSpec? = null,
)

/** [files] are the game's OBB file names in `Android/obb/<package>`, in the order the patch kit numbers them. */
data class ObbPatchSpec(val files: List<String>)
