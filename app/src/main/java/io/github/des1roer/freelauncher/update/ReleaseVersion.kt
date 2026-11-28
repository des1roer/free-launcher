package io.github.des1roer.freelauncher.update

/** Compares stable release tags numerically (v0.10.0 > 0.9.4), never by text or publication date. */
object ReleaseVersion {
    private val pattern = Regex("""v?(\d{1,9})\.(\d{1,9})\.(\d{1,9})(?:-[A-Za-z0-9.]+)?""")

    fun newer(remote: String, installed: String): Boolean {
        val a = parse(remote) ?: return false
        val b = parse(installed) ?: return false
        for (i in 0 until 3) if (a[i] != b[i]) return a[i] > b[i]
        return false
    }

    private fun parse(version: String): List<Int>? =
        pattern.matchEntire(version.trim())?.groupValues?.drop(1)?.map { it.toInt() }
}
