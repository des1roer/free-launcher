package io.github.des1roer.freelauncher.install

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

sealed interface InstallOutcome {
    data class Success(val entryId: String, val tag: String) : InstallOutcome
    data class Failure(val entryId: String, val status: Int, val message: String?) : InstallOutcome
    data class Uninstalled(val entryId: String) : InstallOutcome
    data class UninstallFailure(val entryId: String, val status: Int, val message: String?) : InstallOutcome
}

/** Bridges [InstallResultReceiver] (which runs outside any Activity/ViewModel scope) back
 * to whichever ViewModel is currently listening. */
object CatalogEventBus {
    private val _events = MutableSharedFlow<InstallOutcome>(extraBufferCapacity = 4)
    val events: SharedFlow<InstallOutcome> = _events

    fun emit(outcome: InstallOutcome) {
        _events.tryEmit(outcome)
    }
}
