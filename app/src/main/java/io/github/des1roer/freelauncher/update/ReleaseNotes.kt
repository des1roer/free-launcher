package io.github.des1roer.freelauncher.update

object ReleaseNotes {
    fun plainText(markdown: String?): String? {
        if (markdown.isNullOrBlank()) return null
        return markdown.replace("\r", "")
            .replace(Regex("(?m)^#{1,6}\\s*"), "")
            .replace(Regex("(?m)^>\\s?"), "")
            .replace(Regex("(?m)^(\\s*)[-*]\\s+"), "$1• ")
            .replace("**", "")
            .replace("`", "")
            .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }
}
