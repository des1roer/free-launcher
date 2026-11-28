package io.github.des1roer.freelauncher.install

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller

const val ACTION_INSTALL_COMPLETE = "io.github.des1roer.freelauncher.INSTALL_COMPLETE"
const val ACTION_UNINSTALL_COMPLETE = "io.github.des1roer.freelauncher.UNINSTALL_COMPLETE"
const val EXTRA_ENTRY_ID = "entry_id"
const val EXTRA_TAG = "release_tag"

class InstallResultReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val entryId = intent.getStringExtra(EXTRA_ENTRY_ID) ?: return
        val tag = intent.getStringExtra(EXTRA_TAG) ?: ""
        val uninstall = intent.action == ACTION_UNINSTALL_COMPLETE
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                // The system needs to show its own confirmation UI (install, update or uninstall).
                // We're outside an Activity context here, so the redirected intent needs its own new task.
                @Suppress("DEPRECATION")
                val confirmationIntent = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                confirmationIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                confirmationIntent?.let { context.startActivity(it) }
            }
            PackageInstaller.STATUS_SUCCESS -> CatalogEventBus.emit(
                if (uninstall) InstallOutcome.Uninstalled(entryId) else InstallOutcome.Success(entryId, tag),
            )
            else -> CatalogEventBus.emit(
                if (uninstall) {
                    InstallOutcome.UninstallFailure(entryId, status, message)
                } else {
                    InstallOutcome.Failure(entryId, status, message)
                },
            )
        }
    }
}
