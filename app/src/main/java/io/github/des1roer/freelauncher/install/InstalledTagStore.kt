package io.github.des1roer.freelauncher.install

import android.content.Context
import androidx.core.content.edit

/**
 * Tracks, per catalog entry id, the GitHub release tag this launcher last installed.
 *
 * This is necessary because `PackageInfo.versionName` cannot be trusted to match a
 * GitHub release tag in general - e.g. nfsu2-recompiled's gradle versionName ("0.14.10")
 * is explicitly unrelated to its release tags ("1.0.X") by that repo's own build-file
 * comment. Comparing installedTag against the latest tag_name is the only reliable way
 * to know whether an update is available.
 */
class InstalledTagStore(context: Context) {
    private val prefs = context.getSharedPreferences("installed_tags", Context.MODE_PRIVATE)

    fun get(entryId: String): String? = prefs.getString(entryId, null)

    fun set(entryId: String, tag: String) {
        prefs.edit { putString(entryId, tag) }
    }

    fun remove(entryId: String) {
        prefs.edit { remove(entryId) }
    }
}
