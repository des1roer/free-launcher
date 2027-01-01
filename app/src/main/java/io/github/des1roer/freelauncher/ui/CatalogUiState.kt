package io.github.des1roer.freelauncher.ui

import io.github.des1roer.freelauncher.catalog.CatalogEntry
import io.github.des1roer.freelauncher.github.ReleaseAsset
import io.github.des1roer.freelauncher.install.GameDataDir
import java.io.File

sealed interface EntryState {
    data object Checking : EntryState
    /** [assets] is one APK or archive, or every volume of a split archive. */
    data class NotInstalled(val latestTag: String, val assets: List<ReleaseAsset>) : EntryState
    data class UpdateAvailable(
        val installedVersionName: String,
        val latestTag: String,
        val assets: List<ReleaseAsset>,
    ) : EntryState
    data class UpToDate(val installedVersionName: String) : EntryState

    /** [progress] in [0f, 1f], or -1f if the total size is unknown (indeterminate). */
    data class Downloading(val progress: Float) : EntryState
    /** Streaming the APK out of a `.apk.7z` into the install session; [progress] in [0f, 1f]. */
    data class Unpacking(val progress: Float) : EntryState
    data object Installing : EntryState
    /** Writing an OBB patch kit into the installed game's OBB files; [progress] in [0f, 1f]. */
    data class Patching(val progress: Float) : EntryState
    /** An OBB patch kit is available, but the game it patches is not installed and the repo doesn't ship it. */
    data object GameRequired : EntryState
    /** The game is installed but hasn't unpacked its OBB files yet: it has to be launched once. */
    data object NeedsFirstLaunch : EntryState
    /** [asset] is the patch kit for the installed game; [update] when an older kit is in place. */
    data class PatchAvailable(val latestTag: String, val asset: ReleaseAsset, val update: Boolean) : EntryState
    data class AwaitingInstallPermission(val files: List<File>, val tag: String) : EntryState
    data object Deleting : EntryState
    data class Error(val message: String) : EntryState
}

data class EntryUiModel(
    val entry: CatalogEntry,
    val state: EntryState,
    val installed: Boolean = false,
    val hasGameFiles: Boolean = false,
)

/** [dataDirs] is null when the launcher has no access to shared storage and can't measure it. */
data class DeleteRequest(
    val entry: CatalogEntry,
    val appInstalled: Boolean,
    val dataDirs: List<GameDataDir>?,
)
