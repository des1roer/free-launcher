package io.github.des1roer.freelauncher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.des1roer.freelauncher.github.ReleaseAsset

@Composable
fun CatalogEntryCard(
    model: EntryUiModel,
    onPrimaryAction: () -> Unit,
    onGrantInstallPermission: () -> Unit,
    onDelete: () -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = model.entry.displayName, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))

            when (val state = model.state) {
                EntryState.Checking -> Text("Проверка…")
                is EntryState.NotInstalled -> Text("Доступно: ${state.latestTag}${sizeSuffix(state.assets)}")
                is EntryState.UpdateAvailable ->
                    Text("${state.installedVersionName} → ${state.latestTag}${sizeSuffix(state.assets)}")
                is EntryState.UpToDate -> Text("Установлено: ${state.installedVersionName}")
                is EntryState.Downloading -> {
                    Text(if (state.progress >= 0f) "Загрузка… ${(state.progress * 100).toInt()}%" else "Загрузка…")
                    Spacer(modifier = Modifier.height(4.dp))
                    if (state.progress >= 0f) {
                        LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
                is EntryState.Unpacking -> {
                    Text("Распаковка… ${(state.progress * 100).toInt()}%")
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                }
                is EntryState.Patching -> {
                    Text("Запись читов… ${(state.progress * 100).toInt()}%")
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                }
                EntryState.GameRequired -> Text("Сначала установите игру и запустите её один раз")
                EntryState.NeedsFirstLaunch -> Text("Запустите игру один раз, чтобы она распаковала данные, затем вернитесь за читами")
                is EntryState.PatchAvailable -> Text("Читы: ${state.latestTag}${sizeSuffix(listOf(state.asset))}")
                EntryState.Installing -> {
                    Text("Установка…")
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                EntryState.Deleting -> {
                    Text("Удаление…")
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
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

            val label = when (val state = model.state) {
                is EntryState.NotInstalled -> "Установить"
                is EntryState.UpdateAvailable -> "Обновить"
                is EntryState.PatchAvailable -> if (state.update) "Обновить читы" else "Установить читы"
                EntryState.NeedsFirstLaunch -> "Играть"
                EntryState.GameRequired -> "Проверить"
                is EntryState.UpToDate -> "Играть"
                is EntryState.Error -> "Повторить"
                else -> null
            }
            val busy = model.state is EntryState.Checking || model.state is EntryState.Downloading ||
                model.state is EntryState.Unpacking || model.state is EntryState.Installing ||
                model.state is EntryState.Patching ||
                model.state is EntryState.Deleting
            val deleteLabel = when {
                busy -> null
                model.installed -> "Удалить"
                model.hasGameFiles -> "Удалить файлы"
                else -> null
            }
            if (label != null || deleteLabel != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (label != null) Button(onClick = onPrimaryAction) { Text(label) }
                    if (deleteLabel != null) OutlinedButton(onClick = onDelete) { Text(deleteLabel) }
                }
            }
        }
    }
}

private fun sizeSuffix(assets: List<ReleaseAsset>): String {
    val bytes = assets.sumOf { it.sizeBytes }
    return if (assets.all { it.sizeBytes > 0 }) " · ${formatSize(bytes)}" else ""
}
