package com.example.autocalendar.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.autocalendar.AutoCalendarApplication
import com.example.autocalendar.ui.screens.AddCarScreen
import com.example.autocalendar.ui.screens.AddReplacementScreen
import com.example.autocalendar.ui.screens.CalendarScreen
import com.example.autocalendar.ui.screens.DashboardScreen
import com.example.autocalendar.ui.screens.ExpensesScreen
import com.example.autocalendar.ui.screens.FluidDetailScreen
import com.example.autocalendar.ui.screens.GarageScreen
import com.example.autocalendar.ui.screens.SettingsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoCalendarApp(
    viewModel: AutoCalendarViewModel = viewModel(
        factory = AutoCalendarViewModel.factory(
            (LocalContext.current.applicationContext as AutoCalendarApplication).container
        )
    )
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.message) {
        val text = viewModel.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeMessage()
    }

    BackHandler(enabled = !viewModel.destination.isTopLevel) {
        viewModel.back()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopBar(viewModel = viewModel)
        },
        bottomBar = {
            if (viewModel.destination.isTopLevel) {
                BottomBar(viewModel = viewModel)
            }
        },
        floatingActionButton = {
            if (viewModel.destination == AppDestination.Dashboard) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.openAddReplacement() },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Добавить замену", fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (viewModel.destination) {
            AppDestination.Dashboard -> DashboardScreen(viewModel, contentModifier)
            AppDestination.Garage -> GarageScreen(viewModel, contentModifier)
            AppDestination.Calendar -> CalendarScreen(viewModel, contentModifier)
            AppDestination.Expenses -> ExpensesScreen(viewModel, contentModifier)
            AppDestination.Settings -> SettingsScreen(viewModel, contentModifier)
            AppDestination.FluidDetail -> FluidDetailScreen(viewModel, contentModifier)
            AppDestination.AddReplacement -> AddReplacementScreen(viewModel, contentModifier)
            AppDestination.AddCar -> AddCarScreen(viewModel, contentModifier)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(viewModel: AutoCalendarViewModel) {
    val destination = viewModel.destination

    TopAppBar(
        title = {
            when (destination) {
                AppDestination.Dashboard -> Column {
                    Text(
                        text = "AutoCalendar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = viewModel.selectedCar.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                AppDestination.FluidDetail -> Text(
                    text = viewModel.selectedFluid?.type?.displayName ?: "Жидкость"
                )
                AppDestination.AddReplacement -> Text("Новая замена")
                AppDestination.AddCar -> Text("Новый автомобиль")
                AppDestination.Garage -> Text("Гараж")
                AppDestination.Calendar -> Text("Календарь")
                AppDestination.Expenses -> Text("Расходы")
                AppDestination.Settings -> Text("Настройки")
            }
        },
        navigationIcon = {
            if (!destination.isTopLevel) {
                IconButton(onClick = viewModel::back) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                }
            }
        },
        actions = {
            if (destination == AppDestination.Dashboard || destination == AppDestination.Garage) {
                IconButton(onClick = viewModel::openSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Настройки")
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
        )
    )
}

@Composable
private fun BottomBar(viewModel: AutoCalendarViewModel) {
    NavigationBar {
        TopLevelDestination.entries.forEach { item ->
            NavigationBarItem(
                selected = viewModel.destination == item.destination,
                onClick = { viewModel.navigateTo(item.destination) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) }
            )
        }
    }
}
