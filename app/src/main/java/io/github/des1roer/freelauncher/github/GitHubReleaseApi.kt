package io.github.des1roer.freelauncher.github

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

/** Thin client for the one GitHub REST endpoint this app needs. No auth, no retries by design -
 * this is a personal app making a handful of manual-refresh requests, well under the
 * unauthenticated rate limit (60/hour). */
class GitHubReleaseApi(
    private val userAgent: String = "FreeLauncher (+https://github.com/des1roer/free-launcher)",
) {
    @Throws(IOException::class)
    fun fetchLatestRelease(owner: String, repo: String): ReleaseInfo {
        val url = URL("https://api.github.com/repos/$owner/$repo/releases/latest")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            // GitHub rejects unauthenticated requests with no/empty User-Agent (403).
            setRequestProperty("User-Agent", userAgent)
            connectTimeout = 15_000
            readTimeout = 15_000
        }
        val code = connection.responseCode
        val body = (if (code in 200..299) connection.inputStream else connection.errorStream)
            ?.bufferedReader()?.use { it.readText() }
            ?: ""
        if (code !in 200..299) {
            throw IOException("GitHub API returned $code for $owner/$repo: $body")
        }
        return parseRelease(body)
    }

    private fun parseRelease(body: String): ReleaseInfo {
        val json = JSONObject(body)
        val assetsJson = json.getJSONArray("assets")
        val assets = buildList {
            for (i in 0 until assetsJson.length()) {
                val asset = assetsJson.getJSONObject(i)
                add(
                    ReleaseAsset(
                        name = asset.getString("name"),
                        downloadUrl = asset.getString("browser_download_url"),
                        sizeBytes = asset.optLong("size", -1L),
                    ),
                )
            }
        }
        return ReleaseInfo(tagName = json.getString("tag_name"), assets = assets)
    }
}
