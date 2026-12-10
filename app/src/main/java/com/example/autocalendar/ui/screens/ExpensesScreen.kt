package com.example.autocalendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.autocalendar.data.expenseEntries
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.ExpenseEntry
import com.example.autocalendar.model.FluidType
import com.example.autocalendar.model.formatRubles
import com.example.autocalendar.model.formatRu
import com.example.autocalendar.model.formatKm
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.EmptyState
import com.example.autocalendar.ui.components.InfoBanner
import com.example.autocalendar.ui.components.SectionHeader

@Composable
fun ExpensesScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
    var allCars by rememberSaveable { mutableStateOf(false) }
    val today = viewModel.todayDate
    val scopeCars: List<Car> = if (allCars) viewModel.cars else listOf(viewModel.selectedCar)
    val entries = scopeCars.expenseEntries()

    val monthNames = listOf(
        "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
        "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
    )
    val monthTotal = entries
        .filter { it.replacement.date.year == today.year && it.replacement.date.month == today.month }
        .sumOf { it.replacement.costRub }
    val yearTotal = entries
        .filter { it.replacement.date.year == today.year }
        .sumOf { it.replacement.costRub }

    val byType = entries
        .groupBy { it.fluid.type }
        .mapValues { (_, items) -> items.sumOf { it.replacement.costRub } }
        .toList()
        .sortedByDescending { it.second }
    val maxCategory = byType.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !allCars,
                    onClick = { allCars = false },
                    label = { Text(viewModel.selectedCar.displayName) }
                )
                FilterChip(
                    selected = allCars,
                    onClick = { allCars = true },
                    label = { Text("Все автомобили") }
                )
            }
        }

        item {
            Text(
                text = "Расходы на жидкости",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Суммы рассчитываются по фактическим записям о заменах (FR-08).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryCard(
                    title = "За месяц",
                    amount = monthTotal,
                    subtitle = "${monthNames[today.monthValue - 1]} ${today.year}",
                    modifier = Modifier.weight(1f)
                )
                SummaryCard(
                    title = "За год",
                    amount = yearTotal,
                    subtitle = today.year.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SectionHeader(title = "По категориям жидкостей")
        }

        if (byType.isEmpty()) {
            item {
                EmptyState(
                    title = "Записей о заменах нет",
                    text = "Добавьте замену, чтобы увидеть расходы по категориям.",
                    icon = Icons.Default.ShoppingCart
                )
            }
        } else {
            items(byType, key = { it.first.name }) { (type, amount) ->
                CategoryRow(
                    type = type,
                    amount = amount,
                    fraction = amount.toFloat() / maxCategory
                )
            }
        }

        item {
            SectionHeader(title = "Последние замены")
        }

        if (entries.isEmpty()) {
            item {
                InfoBanner(text = "В выбранном автомобиле пока нет истории замен.")
            }
        } else {
            items(entries.take(8), key = { it.replacement.id }) { entry ->
                ExpenseEntryCard(entry = entry)
            }
        }

        item {
            OutlinedButton(
                onClick = {
                    viewModel.showMessage(
                        "Экспорт отчёта в PDF/CSV будет подключён на следующем этапе (демо)."
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Выгрузить отчёт")
            }
        }

        item {
            InfoBanner(
                text = "В прототипе отчёт формируется в памяти и показывает структуру данных. " +
                    "В целевой версии PDF/CSV сохраняются через FileProvider (FR-07, FR-16)."
            )
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    amount: Int,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
            )
            Text(
                text = amount.formatRubles(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
private fun CategoryRow(
    type: FluidType,
    amount: Int,
    fraction: Float
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = type.displayName,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = amount.formatRubles(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
private fun ExpenseEntryCard(entry: ExpenseEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.ShoppingCart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.fluid.type.displayName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${entry.car.displayName} · ${entry.replacement.date.formatRu()} · " +
                    entry.replacement.mileageKm.formatKm(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = entry.replacement.costRub.formatRubles(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
