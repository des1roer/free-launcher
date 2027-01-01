package io.github.des1roer.freelauncher.ui

import android.app.ActivityManager
import android.app.Application
import android.content.pm.PackageInstaller
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.des1roer.freelauncher.catalog.CatalogEntry
import io.github.des1roer.freelauncher.catalog.CatalogSource
import io.github.des1roer.freelauncher.catalog.DeviceProfile
import io.github.des1roer.freelauncher.catalog.PatchKitAssetSelector
import io.github.des1roer.freelauncher.catalog.ReleasePicker
import io.github.des1roer.freelauncher.catalog.SplitArchive
import io.github.des1roer.freelauncher.github.GitHubReleaseApi
import io.github.des1roer.freelauncher.github.ReleaseAsset
import io.github.des1roer.freelauncher.install.ApkDownloader
import io.github.des1roer.freelauncher.install.ApkInstaller
import io.github.des1roer.freelauncher.install.ArchivedApk
import io.github.des1roer.freelauncher.install.CatalogEventBus
import io.github.des1roer.freelauncher.install.GameDataStore
import io.github.des1roer.freelauncher.install.InstallOutcome
import io.github.des1roer.freelauncher.install.InstalledVersion
import io.github.des1roer.freelauncher.install.InstalledTagStore
import io.github.des1roer.freelauncher.install.LaunchHelper
import io.github.des1roer.freelauncher.install.ObbPatchKit
import io.github.des1roer.freelauncher.install.ObbPatchStore
import io.github.des1roer.freelauncher.install.PackageInspector
import io.github.des1roer.freelauncher.install.PackageRemover
import io.github.des1roer.freelauncher.install.StorageAccess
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
    private val remover = PackageRemover(application)
    private val dataStore = GameDataStore(Environment.getExternalStorageDirectory())
    private val obbPatchStore = ObbPatchStore(application.filesDir)
    private val deleteFilesAfterUninstall = mutableMapOf<String, Boolean>()
    private val catalogSource = CatalogSource(application)
    private var catalog: List<CatalogEntry> = catalogSource.local()

    private val _entries = MutableStateFlow(
        catalog.map { EntryUiModel(it, EntryState.Checking) },
    )
    val entries: StateFlow<List<EntryUiModel>> = _entries.asStateFlow()

    private val _deleteRequest = MutableStateFlow<DeleteRequest?>(null)
    val deleteRequest: StateFlow<DeleteRequest?> = _deleteRequest.asStateFlow()

    init {
        refreshAll()
        viewModelScope.launch { loadRemoteCatalog() }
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
                    is InstallOutcome.Uninstalled -> entryById(outcome.entryId)?.let { onUninstalled(it) }
                    is InstallOutcome.UninstallFailure -> entryById(outcome.entryId)?.let { entry ->
                        deleteFilesAfterUninstall.remove(entry.id)
                        if (outcome.status == PackageInstaller.STATUS_FAILURE_ABORTED) {
                            refreshOne(entry)
                        } else {
                            update(entry.id) {
                                EntryState.Error("Не удалось удалить (${outcome.status}): ${outcome.message}")
                            }
                        }
                    }
                }
            }
        }
    }

    fun refreshAll() {
        catalog.forEach(::refreshOne)
    }

    private suspend fun loadRemoteCatalog() {
        val remote = try {
            withContext(Dispatchers.IO) { catalogSource.fetchRemote() }
        } catch (e: IOException) {
            return
        }
        if (remote == catalog) return
        val previous = catalog
        catalog = remote
        _entries.update { models ->
            remote.map { entry -> models.firstOrNull { it.entry == entry } ?: EntryUiModel(entry, EntryState.Checking) }
        }
        remote.filter { it !in previous }.forEach(::refreshOne)
    }

    fun refreshOne(entry: CatalogEntry) {
        viewModelScope.launch {
            update(entry.id) { EntryState.Checking }
            val installedPkg = inspector.installedVersion(entry.packageId)
            val hasGameFiles = StorageAccess.granted(getApplication()) &&
                withContext(Dispatchers.IO) { dataStore.hasData(entry) }
            _entries.update { list ->
                list.map {
                    if (it.entry.id == entry.id) it.copy(installed = installedPkg != null, hasGameFiles = hasGameFiles) else it
                }
            }
            try {
                if (entry.obbPatch != null) {
                    val state = obbPatchState(entry, installedPkg)
                    update(entry.id) { state }
                    return@launch
                }
                val release = withContext(Dispatchers.IO) {
                    api.fetchLatestRelease(entry.githubOwner, entry.githubRepo)
                }
                val assets = entry.assetSelector.select(release.assets, DeviceProfile.current)
                    ?.let { SplitArchive.volumes(it, release.assets) }
                val installedTag = tagStore.get(entry.id)
                update(entry.id) {
                    when {
                        assets == null -> EntryState.Error("No compatible asset in ${release.tagName}")
                        installedPkg == null -> EntryState.NotInstalled(release.tagName, assets)
                        installedTag == release.tagName -> EntryState.UpToDate(installedPkg.versionName)
                        else -> EntryState.UpdateAvailable(installedPkg.versionName, release.tagName, assets)
                    }
                }
            } catch (e: IOException) {
                update(entry.id) { EntryState.Error(e.message ?: "network error") }
            }
        }
    }

    /** The game itself comes from the newest release that has it, the patch kit from the newest
     * release with a `.zip`: a repo like xcom2-gold publishes them separately. */
    @Throws(IOException::class)
    private suspend fun obbPatchState(entry: CatalogEntry, installedPkg: InstalledVersion?): EntryState {
        val releases = withContext(Dispatchers.IO) { api.fetchReleases(entry.githubOwner, entry.githubRepo) }
        if (installedPkg == null) {
            val game = ReleasePicker.newest(releases, entry.assetSelector, DeviceProfile.current)
            return if (game != null) EntryState.NotInstalled(game.tag, game.assets) else EntryState.GameRequired
        }
        val kit = ReleasePicker.newest(releases, PatchKitAssetSelector, DeviceProfile.current)
            ?: return EntryState.UpToDate(installedPkg.versionName)
        val files = obbFiles(entry)
        val canSeeObb = getApplication<Application>().packageManager.canRequestPackageInstalls()
        if (canSeeObb && !withContext(Dispatchers.IO) { files.all(File::isFile) }) return EntryState.NeedsFirstLaunch
        val patchTag = tagStore.get(patchTagKey(entry))
        val regions = obbPatchStore.load(entry.id)
        val applied = patchTag != null && regions != null && withContext(Dispatchers.IO) {
            try {
                ObbPatchKit.isApplied(regions, files)
            } catch (e: IOException) {
                false
            }
        }
        return when {
            applied && patchTag == kit.tag -> EntryState.UpToDate("${installedPkg.versionName} · читы $patchTag")
            else -> EntryState.PatchAvailable(kit.tag, kit.assets.single(), update = applied)
        }
    }

    private fun patchTagKey(entry: CatalogEntry) = "${entry.id}#patch"

    fun onResumed() {
        _entries.value.filter { it.state is EntryState.NeedsFirstLaunch }.forEach { refreshOne(it.entry) }
    }

    private fun obbFiles(entry: CatalogEntry): List<File> {
        val dir = File(Environment.getExternalStorageDirectory(), "Android/obb/${entry.packageId}")
        return entry.obbPatch?.files.orEmpty().map { File(dir, it) }
    }

    fun onPrimaryAction(entry: CatalogEntry) {
        when (val state = currentState(entry.id)) {
            is EntryState.UpToDate -> LaunchHelper.launch(getApplication<Application>(), entry.packageId)
            is EntryState.NotInstalled -> startInstall(entry, state.assets, state.latestTag)
            is EntryState.UpdateAvailable -> startInstall(entry, state.assets, state.latestTag)
            is EntryState.PatchAvailable -> startInstall(entry, listOf(state.asset), state.latestTag)
            is EntryState.NeedsFirstLaunch -> LaunchHelper.launch(getApplication<Application>(), entry.packageId)
            is EntryState.GameRequired -> refreshOne(entry)
            is EntryState.Error -> refreshOne(entry)
            else -> Unit
        }
    }

    private fun startInstall(entry: CatalogEntry, assets: List<ReleaseAsset>, tag: String) {
        viewModelScope.launch {
            update(entry.id) { EntryState.Downloading(0f) }
            var shownPercent = -1
            val files = try {
                downloader.downloadAll(assets) { read, total ->
                    val percent = if (total > 0) (read * 100 / total).toInt() else -1
                    if (percent != shownPercent) {
                        shownPercent = percent
                        update(entry.id) { EntryState.Downloading(if (percent >= 0) percent / 100f else -1f) }
                    }
                }
            } catch (e: IOException) {
                update(entry.id) { EntryState.Error(e.message ?: "download failed") }
                return@launch
            }

            val application = getApplication<Application>()
            if (!application.packageManager.canRequestPackageInstalls()) {
                update(entry.id) { EntryState.AwaitingInstallPermission(files, tag) }
                return@launch
            }
            installDownloaded(entry, files, tag)
        }
    }

    fun resumeAfterInstallPermission(entry: CatalogEntry, files: List<File>, tag: String) {
        viewModelScope.launch { installDownloaded(entry, files, tag) }
    }

    private suspend fun installDownloaded(entry: CatalogEntry, files: List<File>, tag: String) {
        if (entry.obbPatch != null && files.single().name.endsWith(".zip", ignoreCase = true)) {
            applyObbPatch(entry, files.single(), tag)
            return
        }
        update(entry.id) { if (ArchivedApk.isArchive(files.first())) EntryState.Unpacking(0f) else EntryState.Installing }
        var shownPercent = 0
        try {
            withContext(Dispatchers.IO) {
                installer.install(files, entry.id, tag) { progress ->
                    val percent = (progress * 100).toInt()
                    if (percent != shownPercent) {
                        shownPercent = percent
                        update(entry.id) { EntryState.Unpacking(percent / 100f) }
                    }
                }
            }
            update(entry.id) { EntryState.Installing }
        } catch (e: IOException) {
            update(entry.id) { EntryState.Error("Не удалось установить: ${e.message}") }
        }
    }

    private suspend fun applyObbPatch(entry: CatalogEntry, kitFile: File, tag: String) {
        update(entry.id) { EntryState.Patching(0f) }
        var shownPercent = 0
        try {
            withContext(Dispatchers.IO) {
                getApplication<Application>().getSystemService(ActivityManager::class.java)
                    .killBackgroundProcesses(entry.packageId)
                val kit = ObbPatchKit.open(kitFile)
                kit.apply(obbFiles(entry)) { progress ->
                    val percent = (progress * 100).toInt()
                    if (percent != shownPercent) {
                        shownPercent = percent
                        update(entry.id) { EntryState.Patching(percent / 100f) }
                    }
                }
                obbPatchStore.save(entry.id, kit.regions)
            }
            tagStore.set(patchTagKey(entry), tag)
            refreshOne(entry)
        } catch (e: IOException) {
            update(entry.id) { EntryState.Error("Не удалось записать читы: ${e.message}") }
        } finally {
            kitFile.delete()
        }
    }

    fun requestDelete(entry: CatalogEntry) {
        viewModelScope.launch {
            val appInstalled = inspector.installedVersion(entry.packageId) != null
            val dirs = if (StorageAccess.granted(getApplication())) {
                withContext(Dispatchers.IO) { dataStore.existing(entry) }
            } else {
                null
            }
            _deleteRequest.value = DeleteRequest(entry, appInstalled, dirs)
        }
    }

    fun cancelDelete() {
        _deleteRequest.value = null
    }

    fun confirmDelete(entry: CatalogEntry, withFiles: Boolean) {
        _deleteRequest.value = null
        if (withFiles && !StorageAccess.granted(getApplication())) {
            update(entry.id) { EntryState.Error("Нет доступа к файлам — файлы игры не удалены") }
            return
        }
        update(entry.id) { EntryState.Deleting }
        if (inspector.installedVersion(entry.packageId) != null) {
            deleteFilesAfterUninstall[entry.id] = withFiles
            remover.uninstall(entry.packageId, entry.id)
        } else {
            viewModelScope.launch { finishDeletion(entry, withFiles) }
        }
    }

    private fun onUninstalled(entry: CatalogEntry) {
        tagStore.remove(entry.id)
        tagStore.remove(patchTagKey(entry))
        obbPatchStore.remove(entry.id)
        val withFiles = deleteFilesAfterUninstall.remove(entry.id) ?: false
        viewModelScope.launch { finishDeletion(entry, withFiles) }
    }

    private suspend fun finishDeletion(entry: CatalogEntry, withFiles: Boolean) {
        val leftovers = if (withFiles) withContext(Dispatchers.IO) { dataStore.delete(entry) } else emptyList()
        if (leftovers.isEmpty()) {
            refreshOne(entry)
        } else {
            update(entry.id) { EntryState.Error("Не удалось удалить: ${leftovers.joinToString()}") }
        }
    }

    private fun entryById(entryId: String): CatalogEntry? = catalog.firstOrNull { it.id == entryId }

    private fun currentState(entryId: String): EntryState? =
        _entries.value.firstOrNull { it.entry.id == entryId }?.state

    private fun update(entryId: String, transform: () -> EntryState) {
        _entries.update { list ->
            list.map { model -> if (model.entry.id == entryId) model.copy(state = transform()) else model }
        }
    }
}
