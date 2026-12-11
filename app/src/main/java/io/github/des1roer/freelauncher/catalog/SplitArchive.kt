package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset

object SplitArchive {
    private const val FIRST_VOLUME = ".7z.001"

    fun isFirstVolume(name: String): Boolean = name.endsWith(FIRST_VOLUME, ignoreCase = true)

    /** [selected] plus, if it is the first volume of a split archive, its following volumes in order. */
    fun volumes(selected: ReleaseAsset, assets: List<ReleaseAsset>): List<ReleaseAsset> {
        if (!isFirstVolume(selected.name)) return listOf(selected)
        val base = selected.name.dropLast(3)
        return generateSequence(1) { it + 1 }
            .map { number -> assets.firstOrNull { it.name.equals(base + number.toString().padStart(3, '0'), ignoreCase = true) } }
            .takeWhile { it != null }
            .filterNotNull()
            .toList()
    }
}
