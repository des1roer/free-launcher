package io.github.des1roer.freelauncher.install

import android.content.Context
import android.content.Intent

object LaunchHelper {
    fun launch(context: Context, packageId: String): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(packageId) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }
}
