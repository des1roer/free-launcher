package io.github.des1roer.freelauncher.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.github.des1roer.freelauncher.update.SelfUpdateRepo
import java.io.File

@Composable
fun SelfUpdateDialogs(
    state: SelfUpdateState,
    whatsNew: WhatsNew?,
    installedVersion: String,
    viewModel: SelfUpdateViewModel,
    onRequestInstallPermission: (resume: () -> Unit) -> Unit,
) {
    val uriHandler = LocalUriHandler.current

    if (whatsNew != null) {
        AlertDialog(
            onDismissRequest = viewModel::closeWhatsNew,
            title = { Text("Обновлено до ${whatsNew.tag}") },
            text = {
                ScrollableText(
                    when {
                        whatsNew.loading -> "Загрузка списка изменений…"
                        whatsNew.notes == null -> "Не удалось загрузить список изменений."
                        else -> whatsNew.notes
                    },
                )
            },
            confirmButton = { TextButton(onClick = viewModel::closeWhatsNew) { Text("OK") } },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.closeWhatsNew()
                    uriHandler.openUri(SelfUpdateRepo.releaseUrl(whatsNew.tag))
                }) { Text("На GitHub") }
            },
        )
        return
    }

    when (state) {
        SelfUpdateState.Idle -> Unit
        SelfUpdateState.Checking -> ProgressDialog("Проверка обновлений", progress = -1f, onHide = viewModel::dismiss)
        is SelfUpdateState.Available -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text("Доступна версия ${state.tag}") },
            text = {
                ScrollableText(
                    "Установлена: $installedVersion" + (state.notes?.let { "\n\n$it" } ?: ""),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (state.apk != null) {
                        viewModel.startUpdate(state.tag, state.apk)
                    } else {
                        viewModel.dismiss()
                        uriHandler.openUri(SelfUpdateRepo.releaseUrl(state.tag))
                    }
                }) { Text("Обновить") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismiss) { Text("Позже") } },
        )
        is SelfUpdateState.Latest -> MessageDialog(
            title = "Обновлений нет",
            message = "Установлена последняя версия ${state.version}.",
            onClose = viewModel::dismiss,
        )
        is SelfUpdateState.Failed -> MessageDialog(title = "Обновление", message = state.message, onClose = viewModel::dismiss)
        is SelfUpdateState.Downloading -> ProgressDialog("Загрузка обновления", progress = state.progress, onHide = null)
        SelfUpdateState.Installing -> MessageDialog(
            title = "Установка обновления",
            message = "Подтвердите установку в системном окне. Лаунчер закроется и обновится.",
            onClose = viewModel::dismiss,
        )
        is SelfUpdateState.AwaitingInstallPermission -> PermissionDialog(
            file = state.file,
            tag = state.tag,
            viewModel = viewModel,
            onRequestInstallPermission = onRequestInstallPermission,
        )
    }
}

@Composable
private fun PermissionDialog(
    file: File,
    tag: String,
    viewModel: SelfUpdateViewModel,
    onRequestInstallPermission: (resume: () -> Unit) -> Unit,
) {
    AlertDialog(
        onDismissRequest = viewModel::dismiss,
        title = { Text("Нужно разрешение") },
        text = { Text("Разрешите лаунчеру устанавливать приложения, чтобы он мог обновить сам себя.") },
        confirmButton = {
            TextButton(onClick = {
                onRequestInstallPermission { viewModel.resumeAfterInstallPermission(file, tag) }
            }) { Text("Открыть настройки") }
        },
        dismissButton = { TextButton(onClick = viewModel::dismiss) { Text("Отмена") } },
    )
}

@Composable
private fun MessageDialog(title: String, message: String, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onClose) { Text("OK") } },
    )
}

@Composable
private fun ProgressDialog(title: String, progress: Float, onHide: (() -> Unit)?) {
    AlertDialog(
        onDismissRequest = { onHide?.invoke() },
        title = { Text(title) },
        text = {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                if (progress >= 0f) {
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            if (onHide != null) TextButton(onClick = onHide) { Text("Скрыть") }
        },
    )
}

@Composable
private fun ScrollableText(text: String) {
    Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
        Text(text)
    }
}
