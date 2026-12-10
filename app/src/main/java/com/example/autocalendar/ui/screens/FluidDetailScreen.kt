package com.example.autocalendar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.autocalendar.R
import com.example.autocalendar.data.sampleCars
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.Replacement
import com.example.autocalendar.model.Urgency
import com.example.autocalendar.model.formatRu
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.StatusPill
import com.example.autocalendar.ui.components.statusColor
import com.example.autocalendar.ui.displayName
import com.example.autocalendar.ui.formatDays
import com.example.autocalendar.ui.formatKm
import com.example.autocalendar.ui.formatRubles
import com.example.autocalendar.ui.remainingKmText
import com.example.autocalendar.ui.theme.AutoCalendarTheme
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun FluidDetailScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
    val car = viewModel.selectedCar
    val fluid = viewModel.selectedFluid ?: return

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { FluidHeader(fluid = fluid, car = car, today = viewModel.todayDate) }
        item { ForecastCard(fluid = fluid, car = car, today = viewModel.todayDate) }
        item {
            ScheduleCard(
                fluid = fluid,
                notificationsEnabled = fluid.notifyEnabled,
                onToggleNotifications = { viewModel.toggleFluidNotification(fluid.id) }
            )
        }
        item {
            Button(
                onClick = { viewModel.openAddReplacement(fluid.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(R.string.action_add_replacement),
                    modifier = Modifier.padding(start = 8.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        item {
            Text(
                text = stringResource(R.string.fluid_history),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (fluid.history.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.fluid_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(fluid.history.sortedByDescending { it.date }, key = { it.id }) { record ->
                HistoryCard(record = record)
            }
        }
    }
}

@Composable
private fun FluidHeader(fluid: Fluid, car: Car, today: java.time.LocalDate) {
    val urgency = fluid.status(car, today)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = fluid.type.displayName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            StatusPill(urgency)
        }
        Text(
            text = stringResource(
                R.string.format_car_fluid_spec,
                car.displayName,
                fluid.brand,
                fluid.spec
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ForecastCard(fluid: Fluid, car: Car, today: java.time.LocalDate) {
    val urgency = fluid.status(car, today)
    val progress = fluid.progress(car, today)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                ForecastMetric(
                    label = stringResource(R.string.label_remaining_km),
                    value = fluid.remainingKm(car).remainingKmText(),
                    accent = urgency.statusColor,
                    modifier = Modifier.weight(1f)
                )
                ForecastMetric(
                    label = stringResource(R.string.label_remaining_days),
                    value = fluid.remainingDays(today).formatDays(),
                    accent = urgency.statusColor,
                    modifier = Modifier.weight(1f)
                )
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(50)),
                color = urgency.statusColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row {
                Text(
                    text = stringResource(
                        R.string.format_consumed_resource,
                        (progress * 100).roundToInt()
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = stringResource(R.string.fluid_style_note),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ForecastMetric(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
private fun ScheduleCard(
    fluid: Fluid,
    notificationsEnabled: Boolean,
    onToggleNotifications: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.fluid_schedule),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            InfoRow(
                label = stringResource(R.string.fluid_interval_km),
                value = fluid.intervalKm.formatKm()
            )
            InfoRow(
                label = stringResource(R.string.fluid_interval_months),
                value = stringResource(R.string.format_interval_months, fluid.intervalMonths)
            )
            InfoRow(
                label = stringResource(R.string.fluid_last_replacement),
                value = fluid.lastReplacedAt.formatRu()
            )
            InfoRow(
                label = stringResource(R.string.fluid_mileage_at_replacement),
                value = fluid.lastReplacedMileageKm.formatKm()
            )
            InfoRow(
                label = stringResource(R.string.fluid_next_planned),
                value = fluid.nextDate().formatRu()
            )
            InfoRow(
                label = stringResource(R.string.fluid_last_cost),
                value = fluid.lastCostRub.formatRubles()
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.fluid_notify),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = stringResource(R.string.fluid_notify_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = notificationsEnabled, onCheckedChange = { onToggleNotifications() })
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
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

@Composable
private fun HistoryCard(record: Replacement) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = record.date.formatRu(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = record.costRub.formatRubles(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = stringResource(
                        R.string.format_history_mileage,
                        record.mileageKm.formatKm(),
                        record.brand
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (record.note.isNotBlank()) {
                    Text(
                        text = record.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                Icons.Default.DateRange,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val fluidPreviewDate: LocalDate = LocalDate.of(2026, 12, 11)
private fun previewCarAndFluid(): Pair<Car, Fluid> {
    val car = sampleCars(fluidPreviewDate).first()
    return car to car.fluids.first()
}

@Preview(showBackground = true)
@Composable
private fun FluidDetailScreenPreview() {
    val viewModel = AutoCalendarViewModel().apply {
        openFluid(selectedCar.fluids.first().id)
    }
    AutoCalendarTheme {
        FluidDetailScreen(viewModel = viewModel)
    }
}

@Preview(showBackground = true)
@Composable
private fun FluidHeaderPreview() {
    val (car, fluid) = previewCarAndFluid()
    AutoCalendarTheme {
        FluidHeader(fluid = fluid, car = car, today = fluidPreviewDate)
    }
}

@Preview(showBackground = true)
@Composable
private fun ForecastCardPreview() {
    val (car, fluid) = previewCarAndFluid()
    AutoCalendarTheme {
        ForecastCard(fluid = fluid, car = car, today = fluidPreviewDate)
    }
}

@Preview(showBackground = true)
@Composable
private fun ForecastMetricPreview() {
    AutoCalendarTheme {
        ForecastMetric(
            label = stringResource(R.string.label_remaining_km),
            value = stringResource(R.string.format_km, "1 250"),
            accent = Urgency.SOON.statusColor
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ScheduleCardPreview() {
    val (_, fluid) = previewCarAndFluid()
    AutoCalendarTheme {
        ScheduleCard(
            fluid = fluid,
            notificationsEnabled = true,
            onToggleNotifications = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun InfoRowPreview() {
    AutoCalendarTheme {
        InfoRow(
            label = stringResource(R.string.fluid_last_replacement),
            value = fluidPreviewDate.formatRu()
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HistoryCardPreview() {
    val (_, fluid) = previewCarAndFluid()
    AutoCalendarTheme {
        HistoryCard(record = fluid.history.first())
    }
}
