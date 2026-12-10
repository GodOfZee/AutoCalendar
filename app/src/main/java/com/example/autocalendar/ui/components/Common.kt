package com.example.autocalendar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.autocalendar.R
import com.example.autocalendar.data.sampleCars
import com.example.autocalendar.model.Car
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.Urgency
import com.example.autocalendar.ui.displayName
import com.example.autocalendar.ui.formatDays
import com.example.autocalendar.ui.formatKm
import com.example.autocalendar.ui.label
import com.example.autocalendar.ui.remainingKmText
import com.example.autocalendar.ui.theme.AutoCalendarTheme
import java.time.LocalDate
import kotlin.math.roundToInt

val Urgency.statusColor: Color
    get() = when (this) {
        Urgency.OVERDUE -> Color(0xFFB3261E)
        Urgency.SOON -> Color(0xFF9A5B00)
        Urgency.OK -> Color(0xFF1B7F4B)
    }

val Urgency.containerColor: Color
    get() = when (this) {
        Urgency.OVERDUE -> Color(0xFFFDE7E5)
        Urgency.SOON -> Color(0xFFFFF1D6)
        Urgency.OK -> Color(0xFFE3F4EA)
    }

@Composable
fun StatusPill(urgency: Urgency, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = urgency.containerColor,
        contentColor = urgency.statusColor,
        shape = RoundedCornerShape(50)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(urgency.statusColor)
            )
            Text(
                text = urgency.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CarSwitcher(
    cars: List<Car>,
    selectedCarId: String,
    onSelect: (String) -> Unit,
    onAddCar: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(cars, key = { it.id }) { car ->
            FilterChip(
                selected = car.id == selectedCarId,
                onClick = { onSelect(car.id) },
                label = { Text(car.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = if (car.id == selectedCarId) {
                    {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                } else {
                    null
                }
            )
        }
        item {
            AssistChip(
                onClick = onAddCar,
                label = { Text(stringResource(R.string.action_add_car_short)) },
                leadingIcon = {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
    }
}

@Composable
fun FluidCard(
    fluid: Fluid,
    car: Car,
    today: java.time.LocalDate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val urgency = fluid.status(car, today)
    val progress = fluid.progress(car, today)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(urgency.statusColor)
            )
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = fluid.type.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${fluid.brand} · ${fluid.spec}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(urgency)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    MetricText(
                        label = stringResource(R.string.label_remaining),
                        value = fluid.remainingKm(car).remainingKmText(),
                        accent = urgency.statusColor
                    )
                    MetricText(
                        label = stringResource(R.string.label_by_time),
                        value = fluid.remainingDays(today).formatDays(),
                        accent = urgency.statusColor
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = urgency.statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(
                            R.string.format_interval,
                            fluid.intervalKm.formatKm(),
                            fluid.intervalMonths
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(
                            R.string.format_percent_of_resource,
                            (progress * 100).roundToInt()
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MetricText(label: String, value: String, accent: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = accent
        )
    }
}

@Composable
fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.Info
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text = text, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun FormErrorCard(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun EmptyState(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.Info
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(40.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun Spacer8() {
    Spacer(modifier = Modifier.height(8.dp))
}

private val previewDate: LocalDate = LocalDate.of(2026, 12, 11)
private fun previewCar(): Car = sampleCars(previewDate).first()

@Preview(showBackground = true)
@Composable
private fun StatusPillPreview() {
    AutoCalendarTheme {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Urgency.entries.forEach { urgency -> StatusPill(urgency) }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SectionHeaderPreview() {
    AutoCalendarTheme {
        SectionHeader(
            title = stringResource(R.string.dashboard_section_fluids),
            trailing = stringResource(R.string.dashboard_status_all_ok),
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CarSwitcherPreview() {
    AutoCalendarTheme {
        CarSwitcher(
            cars = sampleCars(previewDate),
            selectedCarId = "car-camry",
            onSelect = {},
            onAddCar = {},
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FluidCardPreview() {
    val car = previewCar()
    AutoCalendarTheme {
        FluidCard(
            fluid = car.fluids.first(),
            car = car,
            today = previewDate,
            onClick = {},
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MetricTextPreview() {
    AutoCalendarTheme {
        MetricText(
            label = stringResource(R.string.label_remaining),
            value = stringResource(R.string.format_km, "1 250"),
            accent = Urgency.SOON.statusColor
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun InfoBannerPreview() {
    AutoCalendarTheme {
        InfoBanner(
            text = stringResource(R.string.garage_info, 3),
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FormErrorCardPreview() {
    AutoCalendarTheme {
        FormErrorCard(
            text = stringResource(R.string.error_brand_required),
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EmptyStatePreview() {
    AutoCalendarTheme {
        EmptyState(
            title = stringResource(R.string.dashboard_empty_title),
            text = stringResource(R.string.dashboard_empty_text)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun Spacer8Preview() {
    AutoCalendarTheme {
        Spacer8()
    }
}
