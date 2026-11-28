package io.github.des1roer.freelauncher.update

import android.content.Context
import androidx.core.content.edit
import androidx.core.content.pm.PackageInfoCompat
import io.github.des1roer.freelauncher.github.GitHubReleaseApi
import io.github.des1roer.freelauncher.github.ReleaseAsset
import java.io.IOException
import java.util.concurrent.TimeUnit
import org.json.JSONException

data class SelfRelease(val tag: String, val notes: String, val apk: ReleaseAsset?)

class SelfUpdater(private val context: Context, private val api: GitHubReleaseApi = GitHubReleaseApi()) {

    private val prefs = context.getSharedPreferences("self_update", Context.MODE_PRIVATE)
    private val packageInfo get() = context.packageManager.getPackageInfo(context.packageName, 0)

    val installedVersion: String get() = packageInfo.versionName ?: "0.0.0"

    /** Blocking. Reuses the last answer for [CACHE_HOURS] unless [force]d by a manual check. */
    @Throws(IOException::class)
    fun latest(force: Boolean): SelfRelease {
        val age = System.currentTimeMillis() - prefs.getLong(KEY_LAST_CHECK, 0)
        if (!force && age >= 0 && age < TimeUnit.HOURS.toMillis(CACHE_HOURS)) cached()?.let { return it }
        val release = try {
            api.fetchLatestRelease(SelfUpdateRepo.OWNER, SelfUpdateRepo.REPO)
        } catch (e: JSONException) {
            throw IOException("Unexpected GitHub response", e)
        }
        val apk = SelfUpdateRepo.apkAsset(release)
        prefs.edit {
            putLong(KEY_LAST_CHECK, System.currentTimeMillis())
            putString(KEY_TAG, release.tagName)
            putString(KEY_NOTES, release.notes)
            putString(KEY_APK_NAME, apk?.name)
            putString(KEY_APK_URL, apk?.downloadUrl)
            putLong(KEY_APK_SIZE, apk?.sizeBytes ?: -1L)
        }
        return SelfRelease(release.tagName, release.notes, apk)
    }

    private fun cached(): SelfRelease? {
        val tag = prefs.getString(KEY_TAG, null) ?: return null
        val name = prefs.getString(KEY_APK_NAME, null)
        val url = prefs.getString(KEY_APK_URL, null)
        val apk = if (name != null && url != null) ReleaseAsset(name, url, prefs.getLong(KEY_APK_SIZE, -1L)) else null
        return SelfRelease(tag, prefs.getString(KEY_NOTES, "") ?: "", apk)
    }

    fun shouldNotify(tag: String): Boolean = prefs.getString(KEY_NOTIFIED, "") != tag

    fun markNotified(tag: String) = prefs.edit { putString(KEY_NOTIFIED, tag) }

    // Builds older than this record have none, so their first update is detected by install times.
    fun pendingWhatsNew(): String? {
        val info = packageInfo
        val current = PackageInfoCompat.getLongVersionCode(info)
        val previous = prefs.getLong(KEY_SEEN_VERSION_CODE, 0)
        if (previous != current) {
            val updated = if (previous != 0L) current > previous else info.lastUpdateTime > info.firstInstallTime
            prefs.edit {
                putLong(KEY_SEEN_VERSION_CODE, current)
                if (updated) putString(KEY_WHATS_NEW, SelfUpdateRepo.releaseTag(installedVersion)) else remove(KEY_WHATS_NEW)
            }
        }
        return prefs.getString(KEY_WHATS_NEW, null)
    }

    fun whatsNewSeen() = prefs.edit { remove(KEY_WHATS_NEW) }

    /** Blocking. Release notes of [tag], or null when GitHub can't be reached. */
    fun notes(tag: String): String? = try {
        api.fetchReleaseByTag(SelfUpdateRepo.OWNER, SelfUpdateRepo.REPO, tag).notes
    } catch (e: IOException) {
        null
    } catch (e: JSONException) {
        null
    }

    private companion object {
        const val CACHE_HOURS = 6L
        const val KEY_LAST_CHECK = "last_check"
        const val KEY_TAG = "latest_tag"
        const val KEY_NOTES = "latest_notes"
        const val KEY_APK_NAME = "latest_apk_name"
        const val KEY_APK_URL = "latest_apk_url"
        const val KEY_APK_SIZE = "latest_apk_size"
        const val KEY_NOTIFIED = "notified_tag"
        const val KEY_SEEN_VERSION_CODE = "seen_version_code"
        const val KEY_WHATS_NEW = "whats_new"
    }
}
