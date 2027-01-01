package io.github.des1roer.freelauncher.install

import java.io.File
import java.io.IOException

/** Keeps the regions of the last patch kit applied to each catalog entry, to tell later whether
 * the game's OBB files still hold it (reinstalling the game brings the original files back). */
class ObbPatchStore(filesDir: File) {
    private val dir = File(filesDir, "obb_patches")

    fun save(entryId: String, regions: List<ObbPatchKit.Region>) {
        dir.mkdirs()
        file(entryId).writeText(
            regions.joinToString("\n") {
                "${it.file} ${it.startBlock} ${it.blockCount} ${it.originalSha1} ${it.patchedSha1} ${it.blob}"
            },
        )
    }

    fun load(entryId: String): List<ObbPatchKit.Region>? = try {
        file(entryId).takeIf(File::isFile)?.readText()?.let(ObbPatchKit::parseRegions)
    } catch (e: IOException) {
        null
    }

    fun remove(entryId: String) {
        file(entryId).delete()
    }

    private fun file(entryId: String) = File(dir, "$entryId.txt")
}
