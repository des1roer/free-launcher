package io.github.des1roer.freelauncher.ui

import java.util.Locale

fun formatSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format(Locale.ROOT, "%.1f ГБ", mb / 1024) else String.format(Locale.ROOT, "%.0f МБ", mb)
}
