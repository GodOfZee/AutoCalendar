package com.example.autocalendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.autocalendar.R
import com.example.autocalendar.data.sampleCars
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.CarSwitcher
import com.example.autocalendar.ui.components.EmptyState
import com.example.autocalendar.ui.components.FluidCard
import com.example.autocalendar.ui.components.SectionHeader
import com.example.autocalendar.ui.components.StatusPill
import com.example.autocalendar.ui.components.statusColor
import com.example.autocalendar.ui.displayName
import com.example.autocalendar.ui.formatDays
import com.example.autocalendar.ui.formatKm
import com.example.autocalendar.ui.remainingKmText
import com.example.autocalendar.ui.theme.AutoCalendarTheme
import java.time.LocalDate

@Composable
fun DashboardScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
    val car = viewModel.selectedCar
    val today = viewModel.todayDate
    val fluids = viewModel.dashboardFluids()
    val attention = viewModel.attentionCount()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CarSwitcher(
                cars = viewModel.cars,
                selectedCarId = car.id,
                onSelect = viewModel::selectCar,
                onAddCar = viewModel::openAddCar
            )
        }

        item {
            CarHeroCard(
                car = car,
                today = today,
                onOpenGarage = { viewModel.navigateTo(com.example.autocalendar.ui.AppDestination.Garage) }
            )
        }

        item {
            SectionHeader(
                title = stringResource(R.string.dashboard_section_fluids),
                trailing = when {
                    attention == 0 -> stringResource(R.string.dashboard_status_all_ok)
                    car.overdueCount(today) > 0 ->
                        stringResource(R.string.dashboard_attention_count, attention)
                    else -> stringResource(R.string.dashboard_soon_count, attention)
                }
            )
        }

        if (fluids.isEmpty()) {
            item {
                EmptyState(
                    title = stringResource(R.string.dashboard_empty_title),
                    text = stringResource(R.string.dashboard_empty_text)
                )
            }
        } else {
            items(fluids, key = { it.id }) { fluid ->
                FluidCard(
                    fluid = fluid,
                    car = car,
                    today = today,
                    onClick = { viewModel.openFluid(fluid.id) }
                )
            }
        }

        item {
            NextServiceHint(car = car, nextFluid = viewModel.nextUpcoming(), today = today)
        }
    }
}

@Composable
private fun CarHeroCard(
    car: Car,
    today: LocalDate,
    onOpenGarage: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .then(Modifier)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = Color(car.accentColor),
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = car.brand.take(1),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = car.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (car.vin.isBlank()) {
                            stringResource(R.string.vin_not_specified)
                        } else {
                            stringResource(R.string.format_vin, car.vin)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    urgency = when {
                        car.overdueCount(today) > 0 -> com.example.autocalendar.model.Urgency.OVERDUE
                        car.attentionCount(today) > 0 -> com.example.autocalendar.model.Urgency.SOON
                        else -> com.example.autocalendar.model.Urgency.OK
                    }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                HeroMetric(stringResource(R.string.label_mileage), car.mileageKm.formatKm())
                HeroMetric(stringResource(R.string.label_mode), car.drivingMode.displayName)
                HeroMetric(stringResource(R.string.label_fluids), car.fluids.size.toString())
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(
                        R.string.format_wear_coefficient,
                        "%.2f".format(car.drivingMode.wearCoefficient)
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpenGarage) {
                    Text(stringResource(R.string.nav_garage))
                }
            }
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun NextServiceHint(
    car: Car,
    nextFluid: Fluid?,
    today: LocalDate
) {
    if (nextFluid == null) return
    val urgency = nextFluid.status(car, today)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.next_service_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = nextFluid.type.displayName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${nextFluid.remainingDays(today).formatDays()} · " +
                    nextFluid.remainingKm(car).remainingKmText(),
                style = MaterialTheme.typography.bodySmall,
                color = urgency.statusColor
            )
        }
    }
    Spacer(modifier = Modifier.height(2.dp))
}

private val dashboardPreviewDate: LocalDate = LocalDate.of(2026, 12, 11)

@Preview(showBackground = true)
@Composable
private fun DashboardScreenPreview() {
    AutoCalendarTheme {
        DashboardScreen(viewModel = AutoCalendarViewModel())
    }
}

@Preview(showBackground = true)
@Composable
private fun CarHeroCardPreview() {
    val car = sampleCars(dashboardPreviewDate).first()
    AutoCalendarTheme {
        CarHeroCard(
            car = car,
            today = dashboardPreviewDate,
            onOpenGarage = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HeroMetricPreview() {
    AutoCalendarTheme {
        HeroMetric(
            label = stringResource(R.string.label_mileage),
            value = stringResource(R.string.format_km, "84 200")
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun NextServiceHintPreview() {
    val car = sampleCars(dashboardPreviewDate).first()
    AutoCalendarTheme {
        NextServiceHint(
            car = car,
            nextFluid = car.fluids.first(),
            today = dashboardPreviewDate
        )
    }
}
