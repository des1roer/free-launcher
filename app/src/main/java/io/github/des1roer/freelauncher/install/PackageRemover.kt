package io.github.des1roer.freelauncher.install

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

class PackageRemover(private val context: Context) {

    fun uninstall(packageId: String, entryId: String) {
        val resultIntent = Intent(context, InstallResultReceiver::class.java).apply {
            action = ACTION_UNINSTALL_COMPLETE
            putExtra(EXTRA_ENTRY_ID, entryId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            entryId.hashCode(),
            resultIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        context.packageManager.packageInstaller.uninstall(packageId, pendingIntent.intentSender)
    }
}
