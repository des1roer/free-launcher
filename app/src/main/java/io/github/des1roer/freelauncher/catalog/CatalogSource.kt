package io.github.des1roer.freelauncher.catalog

import android.content.Context
import androidx.core.content.edit
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONException

/** The game list: the last copy fetched from the repository, or the one bundled into the APK. */
class CatalogSource(private val context: Context) {
    private val prefs = context.getSharedPreferences("catalog", Context.MODE_PRIVATE)

    fun local(): List<CatalogEntry> =
        prefs.getString(KEY_JSON, null)?.let(::parseOrNull) ?: CatalogJson.parse(bundled())

    @Throws(IOException::class)
    fun fetchRemote(): List<CatalogEntry> {
        val text = download()
        val entries = parseOrNull(text)
        if (entries.isNullOrEmpty()) throw IOException("catalog.json has no usable games")
        prefs.edit { putString(KEY_JSON, text) }
        return entries
    }

    private fun bundled(): String = context.assets.open("catalog.json").bufferedReader().use { it.readText() }

    private fun parseOrNull(text: String): List<CatalogEntry>? = try {
        CatalogJson.parse(text)
    } catch (e: JSONException) {
        null
    }

    private fun download(): String {
        val connection = (URL(REMOTE_URL).openConnection() as HttpURLConnection).apply {
            setRequestProperty("User-Agent", "FreeLauncher (+https://github.com/des1roer/free-launcher)")
            connectTimeout = 15_000
            readTimeout = 15_000
        }
        try {
            if (connection.responseCode !in 200..299) throw IOException("catalog.json: HTTP ${connection.responseCode}")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val REMOTE_URL = "https://raw.githubusercontent.com/des1roer/free-launcher/main/catalog/catalog.json"
        const val KEY_JSON = "json"
    }
}
