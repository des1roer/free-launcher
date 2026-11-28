package io.github.des1roer.freelauncher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.des1roer.freelauncher.github.ReleaseAsset
import io.github.des1roer.freelauncher.install.ApkDownloader
import io.github.des1roer.freelauncher.install.ApkInstaller
import io.github.des1roer.freelauncher.install.CatalogEventBus
import io.github.des1roer.freelauncher.install.InstallOutcome
import io.github.des1roer.freelauncher.update.ReleaseNotes
import io.github.des1roer.freelauncher.update.ReleaseVersion
import io.github.des1roer.freelauncher.update.SelfUpdater
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val SELF_ENTRY_ID = "free-launcher-self"

sealed interface SelfUpdateState {
    data object Idle : SelfUpdateState
    data object Checking : SelfUpdateState
    data class Available(val tag: String, val notes: String?, val apk: ReleaseAsset?) : SelfUpdateState
    data class Latest(val version: String) : SelfUpdateState
    data class Failed(val message: String) : SelfUpdateState

    /** [progress] in [0f, 1f], or -1f if the total size is unknown. */
    data class Downloading(val progress: Float) : SelfUpdateState
    data object Installing : SelfUpdateState
    data class AwaitingInstallPermission(val file: File, val tag: String) : SelfUpdateState
}

data class WhatsNew(val tag: String, val notes: String?, val loading: Boolean)

class SelfUpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val updater = SelfUpdater(application)
    private val downloader = ApkDownloader(application.cacheDir)
    private val installer = ApkInstaller(application)

    val installedVersion: String = updater.installedVersion

    private val _state = MutableStateFlow<SelfUpdateState>(SelfUpdateState.Idle)
    val state: StateFlow<SelfUpdateState> = _state.asStateFlow()

    private val _whatsNew = MutableStateFlow<WhatsNew?>(null)
    val whatsNew: StateFlow<WhatsNew?> = _whatsNew.asStateFlow()

    private var checking = false

    init {
        updater.pendingWhatsNew()?.let(::loadWhatsNew)
        check(manual = false)
        viewModelScope.launch {
            CatalogEventBus.events.collect { outcome ->
                if (outcome is InstallOutcome.Failure && outcome.entryId == SELF_ENTRY_ID) {
                    _state.value = SelfUpdateState.Failed(
                        "Обновление не установлено (${outcome.status}): ${outcome.message ?: "без подробностей"}",
                    )
                }
            }
        }
    }

    fun check(manual: Boolean) {
        if (checking) return
        checking = true
        if (manual) _state.value = SelfUpdateState.Checking
        viewModelScope.launch {
            val release = try {
                withContext(Dispatchers.IO) { updater.latest(force = manual) }
            } catch (e: IOException) {
                if (manual) _state.value = SelfUpdateState.Failed("Не удалось проверить обновления: ${e.message}")
                null
            } finally {
                checking = false
            }
            if (release == null) return@launch
            val newer = ReleaseVersion.newer(release.tag, installedVersion)
            when {
                newer && (manual || updater.shouldNotify(release.tag)) -> {
                    updater.markNotified(release.tag)
                    _state.value = SelfUpdateState.Available(release.tag, ReleaseNotes.plainText(release.notes), release.apk)
                }
                manual -> _state.value = SelfUpdateState.Latest(installedVersion)
            }
        }
    }

    fun dismiss() {
        _state.value = SelfUpdateState.Idle
    }

    fun startUpdate(tag: String, apk: ReleaseAsset) {
        viewModelScope.launch {
            _state.value = SelfUpdateState.Downloading(0f)
            val file = try {
                downloader.download(apk) { read, total ->
                    _state.value = SelfUpdateState.Downloading(if (total > 0) read.toFloat() / total else -1f)
                }
            } catch (e: IOException) {
                _state.value = SelfUpdateState.Failed("Не удалось скачать обновление: ${e.message}")
                return@launch
            }
            if (!getApplication<Application>().packageManager.canRequestPackageInstalls()) {
                _state.value = SelfUpdateState.AwaitingInstallPermission(file, tag)
                return@launch
            }
            install(file, tag)
        }
    }

    fun resumeAfterInstallPermission(file: File, tag: String) {
        viewModelScope.launch { install(file, tag) }
    }

    private suspend fun install(file: File, tag: String) {
        _state.value = SelfUpdateState.Installing
        try {
            withContext(Dispatchers.IO) { installer.install(file, SELF_ENTRY_ID, tag) }
        } catch (e: IOException) {
            _state.value = SelfUpdateState.Failed("Не удалось установить обновление: ${e.message}")
        }
    }

    fun closeWhatsNew() {
        updater.whatsNewSeen()
        _whatsNew.value = null
    }

    private fun loadWhatsNew(tag: String) {
        _whatsNew.value = WhatsNew(tag, notes = null, loading = true)
        viewModelScope.launch {
            val notes = withContext(Dispatchers.IO) { updater.notes(tag) }
            _whatsNew.update { it?.copy(notes = ReleaseNotes.plainText(notes), loading = false) }
        }
    }
}
