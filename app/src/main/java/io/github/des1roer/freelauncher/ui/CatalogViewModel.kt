package io.github.des1roer.freelauncher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.des1roer.freelauncher.catalog.Catalog
import io.github.des1roer.freelauncher.catalog.CatalogEntry
import io.github.des1roer.freelauncher.catalog.DeviceProfile
import io.github.des1roer.freelauncher.github.GitHubReleaseApi
import io.github.des1roer.freelauncher.install.ApkDownloader
import io.github.des1roer.freelauncher.install.ApkInstaller
import io.github.des1roer.freelauncher.install.CatalogEventBus
import io.github.des1roer.freelauncher.install.InstallOutcome
import io.github.des1roer.freelauncher.install.InstalledTagStore
import io.github.des1roer.freelauncher.install.LaunchHelper
import io.github.des1roer.freelauncher.install.PackageInspector
import io.github.des1roer.freelauncher.github.ReleaseAsset
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CatalogViewModel(application: Application) : AndroidViewModel(application) {

    private val api = GitHubReleaseApi()
    private val inspector = PackageInspector(application.packageManager)
    private val tagStore = InstalledTagStore(application)
    private val downloader = ApkDownloader(application.cacheDir)
    private val installer = ApkInstaller(application)

    private val _entries = MutableStateFlow(
        Catalog.entries.map { EntryUiModel(it, EntryState.Checking) },
    )
    val entries: StateFlow<List<EntryUiModel>> = _entries.asStateFlow()

    init {
        refreshAll()
        viewModelScope.launch {
            CatalogEventBus.events.collect { outcome ->
                when (outcome) {
                    is InstallOutcome.Success -> {
                        tagStore.set(outcome.entryId, outcome.tag)
                        entryById(outcome.entryId)?.let { refreshOne(it) }
                    }
                    is InstallOutcome.Failure -> update(outcome.entryId) {
                        EntryState.Error("install failed (${outcome.status}): ${outcome.message}")
                    }
                }
            }
        }
    }

    fun refreshAll() {
        Catalog.entries.forEach(::refreshOne)
    }

    fun refreshOne(entry: CatalogEntry) {
        viewModelScope.launch {
            update(entry.id) { EntryState.Checking }
            try {
                val release = withContext(Dispatchers.IO) {
                    api.fetchLatestRelease(entry.githubOwner, entry.githubRepo)
                }
                val asset = entry.assetSelector.select(release.assets, DeviceProfile.current)
                val installedPkg = inspector.installedVersion(entry.packageId)
                val installedTag = tagStore.get(entry.id)
                update(entry.id) {
                    when {
                        asset == null -> EntryState.Error("No compatible asset in ${release.tagName}")
                        installedPkg == null -> EntryState.NotInstalled(release.tagName, asset)
                        installedTag == release.tagName -> EntryState.UpToDate(installedPkg.versionName)
                        else -> EntryState.UpdateAvailable(installedPkg.versionName, release.tagName, asset)
                    }
                }
            } catch (e: IOException) {
                update(entry.id) { EntryState.Error(e.message ?: "network error") }
            }
        }
    }

    fun onPrimaryAction(entry: CatalogEntry) {
        when (val state = currentState(entry.id)) {
            is EntryState.UpToDate -> LaunchHelper.launch(getApplication<Application>(), entry.packageId)
            is EntryState.NotInstalled -> startInstall(entry, state.asset, state.latestTag)
            is EntryState.UpdateAvailable -> startInstall(entry, state.asset, state.latestTag)
            is EntryState.Error -> refreshOne(entry)
            else -> Unit
        }
    }

    private fun startInstall(entry: CatalogEntry, asset: ReleaseAsset, tag: String) {
        viewModelScope.launch {
            update(entry.id) { EntryState.Downloading(0f) }
            val file = try {
                downloader.download(asset) { read, total ->
                    update(entry.id) {
                        EntryState.Downloading(if (total > 0) read.toFloat() / total else -1f)
                    }
                }
            } catch (e: IOException) {
                update(entry.id) { EntryState.Error(e.message ?: "download failed") }
                return@launch
            }

            val application = getApplication<Application>()
            if (!application.packageManager.canRequestPackageInstalls()) {
                update(entry.id) { EntryState.AwaitingInstallPermission(file, tag) }
                return@launch
            }
            update(entry.id) { EntryState.Installing }
            installer.install(file, entry.id, tag)
        }
    }

    fun resumeAfterInstallPermission(entry: CatalogEntry, file: File, tag: String) {
        viewModelScope.launch {
            update(entry.id) { EntryState.Installing }
            installer.install(file, entry.id, tag)
        }
    }

    private fun entryById(entryId: String): CatalogEntry? = Catalog.entries.firstOrNull { it.id == entryId }

    private fun currentState(entryId: String): EntryState? =
        _entries.value.firstOrNull { it.entry.id == entryId }?.state

    private fun update(entryId: String, transform: () -> EntryState) {
        _entries.update { list ->
            list.map { model -> if (model.entry.id == entryId) model.copy(state = transform()) else model }
        }
    }
}
