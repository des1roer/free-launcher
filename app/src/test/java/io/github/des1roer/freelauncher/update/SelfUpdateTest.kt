package io.github.des1roer.freelauncher.update

import io.github.des1roer.freelauncher.github.ReleaseAsset
import io.github.des1roer.freelauncher.github.ReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SelfUpdateTest {

    @Test
    fun `numeric comparison not text`() {
        assertTrue(ReleaseVersion.newer("v0.10.0", "0.9.9"))
        assertTrue(ReleaseVersion.newer("v0.4.0", "0.3.0"))
        assertTrue(ReleaseVersion.newer("v1.0.0", "0.99.99"))
    }

    @Test
    fun `same or older release is not an update`() {
        assertFalse(ReleaseVersion.newer("v0.3.0", "0.3.0"))
        assertFalse(ReleaseVersion.newer("v0.2.9", "0.3.0"))
    }

    @Test
    fun `unparseable versions never trigger an update`() {
        assertFalse(ReleaseVersion.newer("latest", "0.3.0"))
        assertFalse(ReleaseVersion.newer("v0.4.0", "dev"))
        assertFalse(ReleaseVersion.newer("v0.4", "0.3.0"))
    }

    @Test
    fun `suffix after the patch number is ignored`() {
        assertTrue(ReleaseVersion.newer("v0.4.0-beta.1", "0.3.0"))
    }

    private fun release(vararg assets: ReleaseAsset) = ReleaseInfo("v0.4.0", assets.toList())

    @Test
    fun `apk from this repository release is picked`() {
        val apk = ReleaseAsset(
            "free-launcher-0.4.0.apk",
            "https://github.com/des1roer/free-launcher/releases/download/v0.4.0/free-launcher-0.4.0.apk",
            1,
        )
        assertEquals(apk, SelfUpdateRepo.apkAsset(release(apk)))
    }

    @Test
    fun `apk served from elsewhere or another tag is refused`() {
        val foreign = ReleaseAsset("free-launcher-0.4.0.apk", "https://evil.example/free-launcher-0.4.0.apk", 1)
        val otherTag = ReleaseAsset(
            "free-launcher-0.3.0.apk",
            "https://github.com/des1roer/free-launcher/releases/download/v0.3.0/free-launcher-0.3.0.apk",
            1,
        )
        val source = ReleaseAsset(
            "source.zip",
            "https://github.com/des1roer/free-launcher/releases/download/v0.4.0/source.zip",
            1,
        )
        assertNull(SelfUpdateRepo.apkAsset(release(foreign, otherTag, source)))
    }

    @Test
    fun `release notes markdown becomes readable text`() {
        val markdown = "## Changes\r\n\r\n- **Bold** item with `code`\n* [link](https://x.invalid)\n\n\n\n> quote"
        assertEquals("Changes\n\n• Bold item with code\n• link\n\nquote", ReleaseNotes.plainText(markdown))
        assertNull(ReleaseNotes.plainText("  "))
        assertNull(ReleaseNotes.plainText(null))
    }
}
