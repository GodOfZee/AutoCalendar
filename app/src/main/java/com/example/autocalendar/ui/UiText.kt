package com.example.autocalendar.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import com.example.autocalendar.R
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.model.FluidType
import com.example.autocalendar.model.Urgency
import com.example.autocalendar.model.formatNumber

/**
 * Сообщение для пользователя, хранящее ссылку на строковый ресурс.
 * Позволяет ViewModel не зависеть от Context и при этом не хардкодить текст.
 */
data class UiMessage(
    @StringRes val resId: Int,
    val formatArgs: List<Any> = emptyList()
)

@Composable
@ReadOnlyComposable
fun UiMessage.asString(): String = if (formatArgs.isEmpty()) {
    stringResource(resId)
} else {
    stringResource(resId, *formatArgs.toTypedArray())
}

val FluidType.displayName: String
    @Composable
    @ReadOnlyComposable
    get() = stringResource(labelRes)

val DrivingMode.displayName: String
    @Composable
    @ReadOnlyComposable
    get() = stringResource(labelRes)

val DrivingMode.description: String
    @Composable
    @ReadOnlyComposable
    get() = stringResource(descriptionRes)

val Urgency.label: String
    @Composable
    @ReadOnlyComposable
    get() = stringResource(labelRes)

val TopLevelDestination.label: String
    @Composable
    @ReadOnlyComposable
    get() = stringResource(labelRes)

@Composable
@ReadOnlyComposable
fun Int.formatRubles(): String = stringResource(R.string.format_rubles, formatNumber())

@Composable
@ReadOnlyComposable
fun Int.formatKm(): String = stringResource(R.string.format_km, formatNumber())

@Composable
@ReadOnlyComposable
fun Long.formatDays(): String = when {
    this == 0L -> stringResource(R.string.days_expires_today)
    this > 0L -> stringResource(R.string.format_days, this)
    else -> stringResource(R.string.format_days_overdue, -this)
}

@Composable
@ReadOnlyComposable
fun Int.remainingKmText(): String = when {
    this >= 0 -> stringResource(R.string.format_km, formatNumber())
    else -> stringResource(R.string.format_km_overdue, (-this).formatNumber())
}
