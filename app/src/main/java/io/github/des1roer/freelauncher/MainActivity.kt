package io.github.des1roer.freelauncher

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import io.github.des1roer.freelauncher.catalog.DeviceProfile
import io.github.des1roer.freelauncher.install.StorageAccess
import io.github.des1roer.freelauncher.ui.CatalogViewModel
import io.github.des1roer.freelauncher.ui.MainScreen
import io.github.des1roer.freelauncher.ui.SelfUpdateViewModel

private const val TAG = "FreeLauncher"

class MainActivity : ComponentActivity() {

    private val viewModel: CatalogViewModel by viewModels()
    private val selfUpdateViewModel: SelfUpdateViewModel by viewModels()
    private var resumeAfterPermission: (() -> Unit)? = null
    private var resumeAfterStorageAccess: (() -> Unit)? = null

    private val unknownSourcesLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        if (packageManager.canRequestPackageInstalls()) resumeAfterPermission?.invoke()
        resumeAfterPermission = null
    }

    private val allFilesAccessLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { onStorageAccessResult() }

    private val legacyStorageLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { onStorageAccessResult() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "${Build.SOC_MANUFACTURER} ${Build.SOC_MODEL}" else "n/a"
        Log.d(TAG, "SOC=$soc DEVICE=${Build.DEVICE} -> ${DeviceProfile.current}")

        setContent {
            MaterialTheme {
                MainScreen(
                    viewModel = viewModel,
                    selfUpdateViewModel = selfUpdateViewModel,
                    onRequestInstallPermission = { resume ->
                        resumeAfterPermission = resume
                        unknownSourcesLauncher.launch(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:$packageName"),
                            ),
                        )
                    },
                    onRequestStorageAccess = ::requestStorageAccess,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResumed()
    }

    private fun requestStorageAccess(resume: () -> Unit) {
        resumeAfterStorageAccess = resume
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            legacyStorageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        try {
            allFilesAccessLauncher.launch(
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")),
            )
        } catch (e: ActivityNotFoundException) {
            allFilesAccessLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }

    private fun onStorageAccessResult() {
        if (StorageAccess.granted(this)) resumeAfterStorageAccess?.invoke()
        resumeAfterStorageAccess = null
    }
}
