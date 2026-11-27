package io.github.des1roer.freelauncher.install

import android.content.pm.PackageManager
import androidx.core.content.pm.PackageInfoCompat

data class InstalledVersion(val versionName: String, val versionCode: Long)

/** Reads the currently-installed version of a catalog entry's package, if any.
 * Requires the target package to be declared in the <queries> block of the manifest -
 * otherwise this silently returns null for every package on API 30+. */
class PackageInspector(private val packageManager: PackageManager) {
    fun installedVersion(packageId: String): InstalledVersion? = try {
        val info = packageManager.getPackageInfo(packageId, 0)
        InstalledVersion(
            versionName = info.versionName ?: "?",
            versionCode = PackageInfoCompat.getLongVersionCode(info),
        )
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }
}
