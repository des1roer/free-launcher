package io.github.des1roer.freelauncher.catalog

import io.github.des1roer.freelauncher.github.ReleaseAsset
import java.io.File
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogJsonTest {

    @Test
    fun `repository catalog parses completely`() {
        val text = File("../catalog/catalog.json").readText()
        val games = Regex(""""id"\s*:""").findAll(text).count()
        val entries = CatalogJson.parse(text)
        assertEquals(games, entries.size)
        assertTrue(entries.isNotEmpty())
        entries.flatMap { it.sharedDataDirs }.forEach { assertTrue(it, Regex("[A-Za-z0-9_-]+").matches(it)) }
    }

    @Test
    fun `a minimal game gets the auto selector and the repo from its link`() {
        val entry = CatalogJson.parse(
            """{"games":[{"id":"g","name":"Game","repo":"https://github.com/someone/game-port.git","package":"com.example.game"}]}""",
        ).single()
        assertEquals("someone", entry.githubOwner)
        assertEquals("game-port", entry.githubRepo)
        assertEquals("com.example.game", entry.packageId)
        assertEquals(AutoAssetSelector(), entry.assetSelector)
        assertTrue(entry.sharedDataDirs.isEmpty())
    }

    @Test
    fun `owner slash repo works without the github prefix`() {
        val entry = CatalogJson.parse("""{"games":[{"id":"g","name":"G","repo":"des1roer/vcmi","package":"p"}]}""").single()
        assertEquals("des1roer" to "vcmi", entry.githubOwner to entry.githubRepo)
    }

    @Test
    fun `selectors from json match the hand written ones`() {
        val entries = CatalogJson.parse(
            """{"games":[
                {"id":"a","name":"A","repo":"o/a","package":"a","assets":{"selector":"preferred","mustContain":["arm64"],"prefer":["data"]}},
                {"id":"b","name":"B","repo":"o/b","package":"b","assets":{"selector":"cortex-a720","mustContain":["arm64-v8a"]}}
            ]}""",
        )
        assertEquals(PreferredNameAssetSelector(listOf("arm64"), listOf("data")), entries[0].assetSelector)
        assertEquals(CortexA720FastAssetSelector(requiredSubstrings = listOf("arm64-v8a")), entries[1].assetSelector)
    }

    @Test
    fun `an obb patch game keeps its game selector and the kit is the zip`() {
        val entry = CatalogJson.parse(
            """{"games":[{"id":"x","name":"X","repo":"o/x","package":"com.x","assets":{"mustContain":["full"]},
                "obbPatch":{"files":["main.1.com.x.obb","patch.1.com.x.obb"]}}]}""",
        ).single()
        assertEquals(ObbPatchSpec(listOf("main.1.com.x.obb", "patch.1.com.x.obb")), entry.obbPatch)
        assertEquals(AutoAssetSelector(mustContain = listOf("full")), entry.assetSelector)
        assertEquals(
            "kit_patch.zip",
            PatchKitAssetSelector.select(
                listOf(
                    ReleaseAsset("game.apk.7z.001", "u", 1),
                    ReleaseAsset("kit_patch.zip", "u", 1),
                ),
                KnownDevice.OTHER,
            )?.name,
        )
    }

    @Test
    fun `broken games are skipped and the rest survive`() {
        val entries = CatalogJson.parse(
            """{"games":[
                {"id":"no-package","name":"X","repo":"o/x"},
                {"id":"bad-repo","name":"X","repo":"https://gitlab.com/o/x","package":"x"},
                {"id":"bad-selector","name":"X","repo":"o/x","package":"x","assets":{"selector":"magic"}},
                {"id":"escaping-dir","name":"X","repo":"o/x","package":"x","sharedDataDirs":["../DCIM"]},
                {"id":"escaping-obb","name":"X","repo":"o/x","package":"x","obbPatch":{"files":["../x.obb"]}},
                {"id":"no-obb-files","name":"X","repo":"o/x","package":"x","obbPatch":{"files":[]}},
                {"id":"ok","name":"OK","repo":"o/ok","package":"ok"},
                {"id":"ok","name":"Duplicate","repo":"o/dup","package":"dup"}
            ]}""",
        )
        assertEquals(listOf("ok" to "OK"), entries.map { it.id to it.displayName })
    }

    @Test(expected = JSONException::class)
    fun `a document without games is rejected`() {
        CatalogJson.parse("""{"items":[]}""")
    }
}
