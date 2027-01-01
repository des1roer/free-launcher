package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset
import io.github.des1roer.freelauncher.github.ReleaseInfo

/** A release and the assets to download from it (every volume of a split archive). */
data class PickedRelease(val tag: String, val assets: List<ReleaseAsset>)

object ReleasePicker {
    /** The newest of [releases] (newest first, as GitHub lists them) that [selector] finds an asset in. */
    fun newest(releases: List<ReleaseInfo>, selector: AssetSelector, device: KnownDevice): PickedRelease? =
        releases.firstNotNullOfOrNull { release ->
            selector.select(release.assets, device)?.let { PickedRelease(release.tagName, SplitArchive.volumes(it, release.assets)) }
        }
}
