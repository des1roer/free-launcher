package io.github.des1roer.freelauncher.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun CatalogEntryCard(
    model: EntryUiModel,
    onPrimaryAction: () -> Unit,
    onGrantInstallPermission: () -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = model.entry.displayName, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))

            when (val state = model.state) {
                EntryState.Checking -> Text("Проверка…")
                is EntryState.NotInstalled -> Text("Доступно: ${state.latestTag}")
                is EntryState.UpdateAvailable -> Text("${state.installedVersionName} → ${state.latestTag}")
                is EntryState.UpToDate -> Text("Установлено: ${state.installedVersionName}")
                is EntryState.Downloading -> {
                    if (state.progress >= 0f) {
                        LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
                EntryState.Installing -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                is EntryState.AwaitingInstallPermission -> {
                    Text("Нужно разрешение на установку из этого источника")
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onGrantInstallPermission) { Text("Открыть настройки") }
                }
                is EntryState.Error -> Text(
                    text = "Ошибка: ${state.message}",
                    color = MaterialTheme.colorScheme.error,
                )
            }

            val label = when (model.state) {
                is EntryState.NotInstalled -> "Установить"
                is EntryState.UpdateAvailable -> "Обновить"
                is EntryState.UpToDate -> "Играть"
                is EntryState.Error -> "Повторить"
                else -> null
            }
            if (label != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onPrimaryAction) { Text(label) }
            }
        }
    }
}
