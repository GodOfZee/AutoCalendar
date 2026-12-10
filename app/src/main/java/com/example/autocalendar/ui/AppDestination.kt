package com.example.autocalendar.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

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
    val label: String,
    val icon: ImageVector
) {
    DASHBOARD(AppDestination.Dashboard, "Главная", Icons.Default.Home),
    GARAGE(AppDestination.Garage, "Гараж", Icons.AutoMirrored.Filled.List),
    CALENDAR(AppDestination.Calendar, "Календарь", Icons.Default.DateRange),
    EXPENSES(AppDestination.Expenses, "Расходы", Icons.Default.ShoppingCart)
}

val AppDestination.isTopLevel: Boolean
    get() = this in TopLevelDestination.entries.map { it.destination }
