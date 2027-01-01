package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset
import io.github.des1roer.freelauncher.github.ReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReleasePickerTest {

    private fun release(tag: String, vararg names: String) =
        ReleaseInfo(tag, names.map { ReleaseAsset(it, "https://example.invalid/$it", 1) })

    private val xcom2Gold = listOf(
        release("1.0.0", "xcom-2-collection-v1.5.5RC2-full-android-1.ru.apk.7z.001", "xcom-2-collection-v1.5.5RC2-full-android-1.ru.apk.7z.002"),
        release("1.2", "XCOM2_1.5.5RC2_cheats_patch.zip"),
        release("1.1", "XCOM2_1.5.5RC2_cheats_patch.zip"),
        release("1.0", "XCOM2_1.5.5RC2_cheats.apk.7z.001", "XCOM2_1.5.5RC2_cheats.apk.7z.002", "XCOM2_1.5.5RC2_cheats_patch.zip"),
    )
    private val game = AutoAssetSelector(mustContain = listOf("xcom-2-collection"))

    @Test
    fun `the game and the patch kit come from different releases`() {
        assertEquals(
            PickedRelease(
                "1.0.0",
                xcom2Gold[0].assets,
            ),
            ReleasePicker.newest(xcom2Gold, game, KnownDevice.OTHER),
        )
        assertEquals(
            PickedRelease("1.2", xcom2Gold[1].assets),
            ReleasePicker.newest(xcom2Gold, PatchKitAssetSelector, KnownDevice.OTHER),
        )
    }

    @Test
    fun `a newer kit release still finds the game in an older one`() {
        val releases = listOf(release("1.3", "XCOM2_1.5.5RC2_cheats_patch.zip")) + xcom2Gold

        assertEquals("1.0.0", ReleasePicker.newest(releases, game, KnownDevice.OTHER)?.tag)
        assertEquals("1.3", ReleasePicker.newest(releases, PatchKitAssetSelector, KnownDevice.OTHER)?.tag)
    }

    @Test
    fun `nothing matching gives null`() {
        assertNull(ReleasePicker.newest(xcom2Gold.drop(1).take(2), game, KnownDevice.OTHER))
    }
}
