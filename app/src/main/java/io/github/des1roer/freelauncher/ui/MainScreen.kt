package io.github.des1roer.freelauncher.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.des1roer.freelauncher.catalog.CatalogEntry
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: CatalogViewModel,
    onRequestInstallPermission: (CatalogEntry, File, String) -> Unit,
) {
    val entries by viewModel.entries.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(title = { Text("Free Launcher") }) }) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).fillMaxSize()) {
            items(entries, key = { it.entry.id }) { model ->
                CatalogEntryCard(
                    model = model,
                    onPrimaryAction = { viewModel.onPrimaryAction(model.entry) },
                    onGrantInstallPermission = {
                        val state = model.state
                        if (state is EntryState.AwaitingInstallPermission) {
                            onRequestInstallPermission(model.entry, state.file, state.tag)
                        }
                    },
                )
            }
        }
    }
}
