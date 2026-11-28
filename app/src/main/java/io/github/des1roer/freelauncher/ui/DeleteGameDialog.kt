package io.github.des1roer.freelauncher.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
fun DeleteGameDialog(
    request: DeleteRequest,
    onConfirm: (withFiles: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val hasSharedDirs = request.entry.sharedDataDirs.isNotEmpty() && request.dataDirs?.isEmpty() != true
    var withFiles by remember(request) { mutableStateOf(hasSharedDirs) }
    val nothingToDelete = !request.appInstalled && !withFiles

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (request.appInstalled) "Удалить «${request.entry.displayName}»?" else "Удалить файлы игры?")
        },
        text = {
            Column {
                if (request.appInstalled) {
                    Text(
                        "Приложение удалится вместе с его данными в Android/data, " +
                            "включая сохранения, если игра хранит их там. Android попросит подтвердить.",
                    )
                }
                if (hasSharedDirs) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = withFiles, onCheckedChange = { withFiles = it })
                        Text("Удалить файлы игры")
                    }
                    val dirs = request.dataDirs
                    if (dirs == null) {
                        request.entry.sharedDataDirs.forEach { Text("• /storage/emulated/0/$it") }
                        Text(
                            "Размер неизвестен: лаунчер попросит доступ ко всем файлам.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        dirs.forEach { Text("• ${it.path} — ${formatSize(it.bytes)}") }
                    }
                    Text(
                        "Всё в этих папках будет стёрто, включая сохранения и настройки.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(withFiles) }, enabled = !nothingToDelete) {
                Text("Удалить", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

private fun formatSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1024) String.format(Locale.ROOT, "%.1f ГБ", mb / 1024) else String.format(Locale.ROOT, "%.0f МБ", mb)
}
