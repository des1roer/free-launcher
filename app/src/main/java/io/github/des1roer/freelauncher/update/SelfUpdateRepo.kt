package io.github.des1roer.freelauncher.update

import io.github.des1roer.freelauncher.github.ReleaseAsset
import io.github.des1roer.freelauncher.github.ReleaseInfo

object SelfUpdateRepo {
    const val OWNER = "des1roer"
    const val REPO = "free-launcher"
    private const val BASE = "https://github.com/$OWNER/$REPO/releases/"

    fun releaseTag(versionName: String): String = "v$versionName"

    fun releaseUrl(tag: String): String = BASE + "tag/" + tag

    /** Only an APK served from this repository's own release is ever installed over the launcher. */
    fun apkAsset(release: ReleaseInfo): ReleaseAsset? = release.assets.firstOrNull {
        it.name.endsWith(".apk", ignoreCase = true) &&
            it.downloadUrl.startsWith(BASE + "download/" + release.tagName + "/")
    }
}
