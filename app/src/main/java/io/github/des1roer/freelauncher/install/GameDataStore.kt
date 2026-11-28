package io.github.des1roer.freelauncher.install

import io.github.des1roer.freelauncher.catalog.CatalogEntry
import java.io.File

data class GameDataDir(val path: String, val bytes: Long)

class GameDataStore(private val root: File) {

    fun dirs(entry: CatalogEntry): List<File> = entry.sharedDataDirs.map { File(root, it) }

    fun hasData(entry: CatalogEntry): Boolean = dirs(entry).any { it.isDirectory }

    fun existing(entry: CatalogEntry): List<GameDataDir> = dirs(entry)
        .filter { it.isDirectory }
        .map { dir -> GameDataDir(dir.path, dir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }) }

    /** Returns the folders that could not be removed completely. */
    fun delete(entry: CatalogEntry): List<String> = dirs(entry)
        .filter { it.exists() && !it.deleteRecursively() }
        .map { it.path }
}
