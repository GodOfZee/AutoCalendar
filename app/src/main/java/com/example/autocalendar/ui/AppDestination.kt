package com.example.autocalendar.ui

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.autocalendar.R

/** Экраны прототипа. Навигация хранится в состоянии ViewModel. */
sealed interface AppDestination {
    data object Dashboard : AppDestination
    data object Garage : AppDestination
    data object Calendar : AppDestination
    data object Expenses : AppDestination
    data object Settings : AppDestination
    data object FluidDetail : AppDestination
    data object AddReplacement : AppDestination
    data object AddCar : AppDestination
}

/** Пункты нижней навигации. */
enum class TopLevelDestination(
    val destination: AppDestination,
    @StringRes val labelRes: Int,
    val icon: ImageVector
) {
    DASHBOARD(AppDestination.Dashboard, R.string.nav_dashboard, Icons.Default.Home),
    GARAGE(AppDestination.Garage, R.string.nav_garage, Icons.AutoMirrored.Filled.List),
    CALENDAR(AppDestination.Calendar, R.string.nav_calendar, Icons.Default.DateRange),
    EXPENSES(AppDestination.Expenses, R.string.nav_expenses, Icons.Default.ShoppingCart)
}

val AppDestination.isTopLevel: Boolean
    get() = this in TopLevelDestination.entries.map { it.destination }
