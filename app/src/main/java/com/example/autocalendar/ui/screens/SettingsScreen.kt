package com.example.autocalendar.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.InfoBanner

@Composable
fun SettingsScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val stream = uri?.let(context.contentResolver::openOutputStream)
        if (stream != null) {
            viewModel.exportBackup(stream)
        } else {
            viewModel.showMessage("Не удалось открыть файл для записи.")
        }
    }
    val openBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val stream = uri?.let(context.contentResolver::openInputStream)
        if (stream != null) {
            viewModel.importBackup(stream)
        } else {
            viewModel.showMessage("Не удалось открыть файл копии.")
        }
    }
    val createCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        val stream = uri?.let(context.contentResolver::openOutputStream)
        if (stream != null) {
            viewModel.exportCsv(stream)
        } else {
            viewModel.showMessage("Не удалось открыть файл для записи.")
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Настройки",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        SettingsCard(title = "Аккаунт и синхронизация") {
            ToggleRow(
                title = "Синхронизация между устройствами",
                subtitle = if (viewModel.syncEnabled) {
                    "Включена (демо). Данные остаются локальными"
                } else {
                    "Выключена. Приложение полностью офлайн"
                },
                checked = viewModel.syncEnabled,
                onCheckedChange = viewModel::toggleSync
            )
            InfoBanner(
                text = "Аккаунт не обязателен. При включении синхронизации данные " +
                    "объединяются по стратегии last-write-wins (ADR-005)."
            )
        }

        SettingsCard(title = "Уведомления") {
            ToggleRow(
                title = "Push-уведомления",
                subtitle = "Порог: ${viewModel.reminderThresholdKm} км или ${viewModel.reminderThresholdDays} дн.",
                checked = viewModel.notificationsEnabled,
                onCheckedChange = viewModel::toggleNotifications
            )
            Text(
                text = "Порог по пробегу",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(500, 1_000, 2_000).forEach { km ->
                    FilterChip(
                        selected = viewModel.reminderThresholdKm == km,
                        onClick = { viewModel.setReminderThreshold(km = km) },
                        label = { Text("$km км") }
                    )
                }
            }
            Text(
                text = "Порог по времени",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(7, 30, 60).forEach { days ->
                    FilterChip(
                        selected = viewModel.reminderThresholdDays == days,
                        onClick = { viewModel.setReminderThreshold(days = days) },
                        label = { Text("$days дн.") }
                    )
                }
            }
            Text(
                text = "Порог можно настроить отдельно для каждой жидкости на её карточке.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingsCard(title = "Данные") {
            OutlinedButton(
                onClick = {
                    viewModel.showMessage("PDF-отчёт сформирован (демо). В целевой версии — FR-07.")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Экспорт истории в PDF")
            }
            OutlinedButton(
                onClick = { createCsvLauncher.launch("autocalendar-history.csv") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Экспорт истории в CSV")
            }
            OutlinedButton(
                onClick = { createBackupLauncher.launch("autocalendar-backup.json") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Создать резервную копию")
            }
            OutlinedButton(
                onClick = {
                    openBackupLauncher.launch(
                        arrayOf("application/json", "text/plain", "application/octet-stream")
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Восстановить из копии")
            }
        }

        SettingsCard(title = "Демонстрационные данные") {
            Text(
                text = "Сбросить изменения и вернуть три автомобиля с историей замен. " +
                    "Удобно для повторной демонстрации сценариев.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = viewModel::resetDemoData,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Сбросить демо-данные")
            }
        }

        SettingsCard(title = "О приложении") {
            AboutRow("Приложение", "AutoCalendar")
            AboutRow("Версия", "1.0 (финализация прототипа)")
            AboutRow("Платформа", "Android, minSdk 28")
            AboutRow("Стек", "Kotlin, Jetpack Compose, Material 3, DataStore, WorkManager")
            AboutRow("Лабораторная", "ЛР №3 — реализация и тестирование")
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
                text = "Данные хранятся локально в JSON-снимке и Preferences DataStore. " +
                    "Приложение работает офлайн; серверная синхронизация остаётся " +
                    "опциональным расширением (см. docs/LR3.md).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}
