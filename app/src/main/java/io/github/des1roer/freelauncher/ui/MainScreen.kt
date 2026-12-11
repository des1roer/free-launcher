package io.github.des1roer.freelauncher.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.des1roer.freelauncher.install.StorageAccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: CatalogViewModel,
    selfUpdateViewModel: SelfUpdateViewModel,
    onRequestInstallPermission: (resume: () -> Unit) -> Unit,
    onRequestStorageAccess: (resume: () -> Unit) -> Unit,
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val selfUpdate by selfUpdateViewModel.state.collectAsStateWithLifecycle()
    val whatsNew by selfUpdateViewModel.whatsNew.collectAsStateWithLifecycle()
    val deleteRequest by viewModel.deleteRequest.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Free Launcher")
                        Text(
                            text = "Версия ${selfUpdateViewModel.installedVersion}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                },
                actions = {
                    TextButton(onClick = { selfUpdateViewModel.check(manual = true) }) {
                        Text("Обновления")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
            items(entries, key = { it.entry.id }) { model ->
                CatalogEntryCard(
                    model = model,
                    onPrimaryAction = { viewModel.onPrimaryAction(model.entry) },
                    onGrantInstallPermission = {
                        val state = model.state
                        if (state is EntryState.AwaitingInstallPermission) {
                            onRequestInstallPermission {
                                viewModel.resumeAfterInstallPermission(model.entry, state.files, state.tag)
                            }
                        }
                    },
                    onDelete = { viewModel.requestDelete(model.entry) },
                )
            }
        }
    }

    deleteRequest?.let { request ->
        DeleteGameDialog(
            request = request,
            onConfirm = { withFiles ->
                if (withFiles && !StorageAccess.granted(context)) {
                    viewModel.cancelDelete()
                    onRequestStorageAccess { viewModel.confirmDelete(request.entry, withFiles = true) }
                } else {
                    viewModel.confirmDelete(request.entry, withFiles)
                }
            },
            onDismiss = viewModel::cancelDelete,
        )
    }

    SelfUpdateDialogs(
        state = selfUpdate,
        whatsNew = whatsNew,
        installedVersion = selfUpdateViewModel.installedVersion,
        viewModel = selfUpdateViewModel,
        onRequestInstallPermission = onRequestInstallPermission,
    )
}
