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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.autocalendar.R
import com.example.autocalendar.data.sampleCars
import com.example.autocalendar.data.upcomingItems
import com.example.autocalendar.model.UpcomingItem
import com.example.autocalendar.model.formatRu
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.EmptyState
import com.example.autocalendar.ui.components.StatusPill
import com.example.autocalendar.ui.components.statusColor
import com.example.autocalendar.ui.displayName
import com.example.autocalendar.ui.formatDays
import com.example.autocalendar.ui.remainingKmText
import com.example.autocalendar.ui.theme.AutoCalendarTheme
import java.time.LocalDate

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
                    label = { Text(stringResource(R.string.calendar_filter_30)) }
                )
                FilterChip(
                    selected = horizon == 90,
                    onClick = { viewModel.setCalendarHorizon(90) },
                    label = { Text(stringResource(R.string.calendar_filter_90)) }
                )
                Text(
                    text = stringResource(R.string.calendar_overdue_visible),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.calendar_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.calendar_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (items.isEmpty()) {
            item {
                EmptyState(
                    title = stringResource(R.string.calendar_empty_title),
                    text = stringResource(R.string.calendar_empty_text),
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
                    text = stringResource(
                        R.string.calendar_upcoming_planned,
                        item.car.displayName,
                        item.date.formatRu()
                    ),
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

private val calendarPreviewDate: LocalDate = LocalDate.of(2026, 12, 11)

@Preview(showBackground = true)
@Composable
private fun CalendarScreenPreview() {
    AutoCalendarTheme {
        CalendarScreen(viewModel = AutoCalendarViewModel())
    }
}

@Preview(showBackground = true)
@Composable
private fun UpcomingCardPreview() {
    val item = sampleCars(calendarPreviewDate)
        .upcomingItems(calendarPreviewDate, horizonDays = 30)
        .first()
    AutoCalendarTheme {
        UpcomingCard(item = item, onClick = {})
    }
}
