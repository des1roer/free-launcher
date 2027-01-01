package io.github.des1roer.freelauncher.catalog

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Reads `catalog/catalog.json` (format in README); a malformed game is skipped, not the whole catalog. */
object CatalogJson {
    private val DATA_DIR = Regex("[A-Za-z0-9_-]+")
    private val OBB_FILE = Regex("""[A-Za-z0-9_.-]+\.obb""")
    private val REPO = Regex("""^(?:https?://github\.com/)?([\w.-]+)/([\w.-]+?)(?:\.git)?/?$""")

    @Throws(JSONException::class)
    fun parse(text: String): List<CatalogEntry> {
        val games = JSONObject(text).getJSONArray("games")
        return (0 until games.length())
            .mapNotNull { i -> games.optJSONObject(i)?.let(::entry) }
            .distinctBy { it.id }
    }

    private fun entry(json: JSONObject): CatalogEntry? = try {
        val repo = REPO.matchEntire(json.getString("repo").trim())
        val obbPatch = json.optJSONObject("obbPatch")?.let { ObbPatchSpec(strings(it.getJSONArray("files"))) }
        val selector = if (obbPatch != null) PatchKitAssetSelector else selector(json.optJSONObject("assets"))
        val dataDirs = strings(json.optJSONArray("sharedDataDirs"))
        val obbFilesValid = obbPatch == null || (obbPatch.files.isNotEmpty() && obbPatch.files.all(OBB_FILE::matches))
        if (repo == null || selector == null || !dataDirs.all(DATA_DIR::matches) || !obbFilesValid) {
            null
        } else {
            CatalogEntry(
                id = json.getString("id"),
                displayName = json.getString("name"),
                githubOwner = repo.groupValues[1],
                githubRepo = repo.groupValues[2],
                packageId = json.getString("package"),
                assetSelector = selector,
                sharedDataDirs = dataDirs,
                obbPatch = obbPatch,
            )
        }
    } catch (e: JSONException) {
        null
    }

    private fun selector(json: JSONObject?): AssetSelector? {
        val mustContain = strings(json?.optJSONArray("mustContain"))
        val prefer = strings(json?.optJSONArray("prefer"))
        return when (json?.optString("selector", AUTO) ?: AUTO) {
            AUTO -> AutoAssetSelector(mustContain, prefer)
            "preferred" -> PreferredNameAssetSelector(mustContain, prefer)
            "cortex-a720" -> CortexA720FastAssetSelector(requiredSubstrings = mustContain)
            else -> null
        }
    }

    private fun strings(array: JSONArray?): List<String> =
        if (array == null) emptyList() else (0 until array.length()).map { array.getString(it) }

    private const val AUTO = "auto"
}
