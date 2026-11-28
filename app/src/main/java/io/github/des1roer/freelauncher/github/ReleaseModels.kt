package io.github.des1roer.freelauncher.github

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
)

data class ReleaseInfo(
    val tagName: String,
    val assets: List<ReleaseAsset>,
    val notes: String = "",
)
