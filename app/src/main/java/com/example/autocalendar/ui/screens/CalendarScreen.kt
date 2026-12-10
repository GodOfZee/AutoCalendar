package com.example.autocalendar.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.autocalendar.data.upcomingItems
import com.example.autocalendar.model.UpcomingItem
import com.example.autocalendar.model.formatDays
import com.example.autocalendar.model.formatRu
import com.example.autocalendar.model.remainingKmText
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.EmptyState
import com.example.autocalendar.ui.components.StatusPill
import com.example.autocalendar.ui.components.statusColor

@Composable
fun CalendarScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
    val today = viewModel.todayDate
    val horizon = viewModel.calendarHorizonDays
    val items = viewModel.cars.upcomingItems(today, horizon)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = horizon == 30,
                    onClick = { viewModel.setCalendarHorizon(30) },
                    label = { Text("30 дней") }
                )
                FilterChip(
                    selected = horizon == 90,
                    onClick = { viewModel.setCalendarHorizon(90) },
                    label = { Text("90 дней") }
                )
                Text(
                    text = "Просроченные видны всегда",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }
        }

        item {
            Text(
                text = "Календарь ближайших замен",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Список построен по всем автомобилям и отсортирован по срочности. " +
                    "Нажмите на запись, чтобы открыть карточку жидкости.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (items.isEmpty()) {
            item {
                EmptyState(
                    title = "На горизонте замен нет",
                    text = "Попробуйте увеличить горизонт до 90 дней или обновите пробег.",
                    icon = Icons.Default.DateRange
                )
            }
        } else {
            items(items, key = { "${it.car.id}-${it.fluid.id}" }) { item ->
                UpcomingCard(
                    item = item,
                    onClick = { viewModel.openUpcoming(item.car.id, item.fluid.id) }
                )
            }
        }
    }
}

@Composable
private fun UpcomingCard(
    item: UpcomingItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.DateRange,
                contentDescription = null,
                tint = item.urgency.statusColor,
                modifier = Modifier.size(28.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = item.fluid.type.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${item.car.displayName} · по плану ${item.date.formatRu()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${item.remainingDays.formatDays()} · " +
                        item.remainingKm.remainingKmText(),
                    style = MaterialTheme.typography.bodySmall,
                    color = item.urgency.statusColor
                )
            }
            StatusPill(item.urgency)
        }
    }
}
