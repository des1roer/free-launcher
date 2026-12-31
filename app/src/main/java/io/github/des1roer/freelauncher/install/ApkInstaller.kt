package io.github.des1roer.freelauncher.install

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import java.io.File
import java.io.IOException
import java.util.Locale

class ApkInstaller(private val context: Context) {

    @Throws(IOException::class)
    fun install(file: File, entryId: String, tag: String, onUnpackProgress: (Float) -> Unit = {}) =
        install(listOf(file), entryId, tag, onUnpackProgress)

    /** Blocking. Writes the APK (or the APK or `.apks` split set inside a `.7z`, possibly split
     * into [files] volumes) into an install session and commits it. */
    @Throws(IOException::class)
    fun install(files: List<File>, entryId: String, tag: String, onUnpackProgress: (Float) -> Unit = {}) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            try {
                if (ArchivedApk.isArchive(files.first())) {
                    ArchivedApk.open(files).use { apk ->
                        requireFreeSpace(apk.size)
                        apk.forEachApk(
                            onProgress = { read, total -> onUnpackProgress(read.toFloat() / total) },
                        ) { name, size, input ->
                            session.openWrite(name, 0, size).use { output ->
                                input.copyTo(output, BUFFER_SIZE)
                                session.fsync(output)
                            }
                        }
                    }
                } else {
                    val file = files.single()
                    file.inputStream().use { input ->
                        session.openWrite("apk", 0, file.length()).use { output ->
                            input.copyTo(output)
                            session.fsync(output)
                        }
                    }
                }
            } catch (e: IOException) {
                session.abandon()
                files.forEach(File::delete)
                throw e
            }

            val resultIntent = Intent(context, InstallResultReceiver::class.java).apply {
                action = ACTION_INSTALL_COMPLETE
                putExtra(EXTRA_ENTRY_ID, entryId)
                putExtra(EXTRA_TAG, tag)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                sessionId,
                resultIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(pendingIntent.intentSender)
        }
        files.forEach(File::delete)
    }

    private fun requireFreeSpace(apkBytes: Long) {
        val needed = apkBytes + FREE_SPACE_MARGIN
        val free = context.filesDir.usableSpace
        if (free < needed) {
            throw IOException(
                String.format(Locale.ROOT, "недостаточно места: нужно %.1f ГБ, свободно %.1f ГБ", needed / GB, free / GB),
            )
        }
    }

    private companion object {
        const val FREE_SPACE_MARGIN = 512L * 1024 * 1024
        const val BUFFER_SIZE = 256 * 1024
        const val GB = 1024.0 * 1024 * 1024
    }
}
