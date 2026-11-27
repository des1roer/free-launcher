package io.github.des1roer.freelauncher.ui

import io.github.des1roer.freelauncher.catalog.CatalogEntry
import io.github.des1roer.freelauncher.github.ReleaseAsset
import java.io.File

sealed interface EntryState {
    data object Checking : EntryState
    data class NotInstalled(val latestTag: String, val asset: ReleaseAsset) : EntryState
    data class UpdateAvailable(
        val installedVersionName: String,
        val latestTag: String,
        val asset: ReleaseAsset,
    ) : EntryState
    data class UpToDate(val installedVersionName: String) : EntryState

    /** [progress] in [0f, 1f], or -1f if the total size is unknown (indeterminate). */
    data class Downloading(val progress: Float) : EntryState
    data object Installing : EntryState
    data class AwaitingInstallPermission(val file: File, val tag: String) : EntryState
    data class Error(val message: String) : EntryState
}

data class EntryUiModel(val entry: CatalogEntry, val state: EntryState)
