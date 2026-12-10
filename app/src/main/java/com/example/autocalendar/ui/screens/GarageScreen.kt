package com.example.autocalendar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.autocalendar.R
import com.example.autocalendar.data.sampleCars
import com.example.autocalendar.model.Car
import com.example.autocalendar.ui.AppDestination
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.InfoBanner
import com.example.autocalendar.ui.components.StatusPill
import com.example.autocalendar.ui.displayName
import com.example.autocalendar.ui.formatKm
import com.example.autocalendar.ui.theme.AutoCalendarTheme
import java.time.LocalDate

@Composable
fun GarageScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            InfoBanner(
                text = stringResource(R.string.garage_info, viewModel.cars.size)
            )
        }

        items(viewModel.cars, key = { it.id }) { car ->
            CarCard(
                car = car,
                selected = car.id == viewModel.selectedCarId,
                today = viewModel.todayDate,
                onClick = {
                    viewModel.selectCar(car.id)
                    viewModel.navigateTo(AppDestination.Dashboard)
                }
            )
        }

        item {
            Button(
                onClick = viewModel::openAddCar,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(R.string.action_add_car),
                    modifier = Modifier.padding(start = 8.dp),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        item {
            InfoBanner(
                text = stringResource(R.string.garage_tip)
            )
        }
    }
}

@Composable
private fun CarCard(
    car: Car,
    selected: Boolean,
    today: java.time.LocalDate,
    onClick: () -> Unit
) {
    val overdue = car.overdueCount(today)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(Color(car.accentColor), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = car.brand.take(1),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = car.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (car.vin.isBlank()) {
                            stringResource(R.string.vin_not_specified)
                        } else {
                            stringResource(R.string.format_vin, car.vin)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selected) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = stringResource(R.string.garage_selected),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                GarageMetric(stringResource(R.string.label_mileage), car.mileageKm.formatKm())
                GarageMetric(stringResource(R.string.label_mode), car.drivingMode.displayName)
                GarageMetric(stringResource(R.string.label_fluids), car.fluids.size.toString())
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (overdue > 0) {
                    StatusPill(com.example.autocalendar.model.Urgency.OVERDUE)
                    Text(
                        text = stringResource(R.string.garage_overdue_count, overdue),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                } else {
                    StatusPill(com.example.autocalendar.model.Urgency.OK)
                    Text(
                        text = stringResource(R.string.garage_no_overdue),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                TextButton(
                    onClick = onClick,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = if (selected) {
                            stringResource(R.string.garage_open_main)
                        } else {
                            stringResource(R.string.garage_select)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                }
            }
        }
    }
}

@Composable
private fun GarageMetric(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

private val garagePreviewDate: LocalDate = LocalDate.of(2026, 12, 11)

@Preview(showBackground = true)
@Composable
private fun GarageScreenPreview() {
    AutoCalendarTheme {
        GarageScreen(viewModel = AutoCalendarViewModel())
    }
}

@Preview(showBackground = true)
@Composable
private fun CarCardPreview() {
    val car = sampleCars(garagePreviewDate).first()
    AutoCalendarTheme {
        CarCard(
            car = car,
            selected = true,
            today = garagePreviewDate,
            onClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GarageMetricPreview() {
    AutoCalendarTheme {
        GarageMetric(
            label = stringResource(R.string.label_mileage),
            value = stringResource(R.string.format_km, "84 200")
        )
    }
}
