package io.github.des1roer.freelauncher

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
import io.github.des1roer.freelauncher.catalog.CatalogEntry
import io.github.des1roer.freelauncher.catalog.DeviceProfile
import io.github.des1roer.freelauncher.ui.CatalogViewModel
import io.github.des1roer.freelauncher.ui.MainScreen
import java.io.File

private const val TAG = "FreeLauncher"

class MainActivity : ComponentActivity() {

    private val viewModel: CatalogViewModel by viewModels()
    private var pendingPermissionEntry: Triple<CatalogEntry, File, String>? = null

    private val unknownSourcesLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        pendingPermissionEntry?.let { (entry, file, tag) ->
            if (packageManager.canRequestPackageInstalls()) {
                viewModel.resumeAfterInstallPermission(entry, file, tag)
            }
        }
        pendingPermissionEntry = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Log.d(
            TAG,
            "SOC_MANUFACTURER=${Build.SOC_MANUFACTURER} SOC_MODEL=${Build.SOC_MODEL} " +
                "DEVICE=${Build.DEVICE} -> ${DeviceProfile.current}",
        )

        setContent {
            MaterialTheme {
                MainScreen(
                    viewModel = viewModel,
                    onRequestInstallPermission = { entry, file, tag ->
                        pendingPermissionEntry = Triple(entry, file, tag)
                        unknownSourcesLauncher.launch(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:$packageName"),
                            ),
                        )
                    },
                )
            }
        }
    }
}
