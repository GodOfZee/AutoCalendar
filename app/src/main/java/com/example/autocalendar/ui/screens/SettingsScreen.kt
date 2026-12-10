package com.example.autocalendar.ui.screens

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.InfoBanner

@Composable
fun SettingsScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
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
                subtitle = "Порог: 1 000 км или 30 дней до замены",
                checked = viewModel.notificationsEnabled,
                onCheckedChange = viewModel::toggleNotifications
            )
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
                onClick = {
                    viewModel.showMessage("CSV-файл подготовлен (демо). В целевой версии — FR-16.")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Экспорт истории в CSV")
            }
            OutlinedButton(
                onClick = {
                    viewModel.showMessage("Резервная копия создана (демо). В целевой версии — FR-11.")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Создать резервную копию")
            }
            OutlinedButton(
                onClick = {
                    viewModel.showMessage("Восстановление из копии (демо). Проверка целостности — FR-11.")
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
            AboutRow("Версия", "1.0 (интерактивный прототип)")
            AboutRow("Платформа", "Android, minSdk 28")
            AboutRow("Стек", "Kotlin, Jetpack Compose, Material 3")
            AboutRow("Лабораторная", "ЛР №2 — архитектура и прототип")
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
                text = "Прототип использует in-memory репозиторий. Целевая версия — Room + " +
                    "DataStore + опциональная синхронизация (см. ADR-003, ADR-005).",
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
