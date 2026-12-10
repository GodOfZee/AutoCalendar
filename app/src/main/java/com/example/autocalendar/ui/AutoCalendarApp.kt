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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.autocalendar.R
import com.example.autocalendar.ui.screens.AddCarScreen
import com.example.autocalendar.ui.screens.AddReplacementScreen
import com.example.autocalendar.ui.screens.CalendarScreen
import com.example.autocalendar.ui.screens.DashboardScreen
import com.example.autocalendar.ui.screens.ExpensesScreen
import com.example.autocalendar.ui.screens.FluidDetailScreen
import com.example.autocalendar.ui.screens.GarageScreen
import com.example.autocalendar.ui.screens.SettingsScreen
import com.example.autocalendar.ui.theme.AutoCalendarTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoCalendarApp(
    viewModel: AutoCalendarViewModel = viewModel()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel.message) {
        val message = viewModel.message ?: return@LaunchedEffect
        val text = if (message.formatArgs.isEmpty()) {
            context.getString(message.resId)
        } else {
            context.getString(message.resId, *message.formatArgs.toTypedArray())
        }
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
                    text = { Text(stringResource(R.string.action_add_replacement), fontWeight = FontWeight.SemiBold) },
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
                        text = stringResource(R.string.app_name),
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
                    text = viewModel.selectedFluid?.type?.displayName
                        ?: stringResource(R.string.title_fluid_fallback)
                )
                AppDestination.AddReplacement -> Text(stringResource(R.string.title_new_replacement))
                AppDestination.AddCar -> Text(stringResource(R.string.title_new_car))
                AppDestination.Garage -> Text(stringResource(R.string.nav_garage))
                AppDestination.Calendar -> Text(stringResource(R.string.nav_calendar))
                AppDestination.Expenses -> Text(stringResource(R.string.nav_expenses))
                AppDestination.Settings -> Text(stringResource(R.string.title_settings))
            }
        },
        navigationIcon = {
            if (!destination.isTopLevel) {
                IconButton(onClick = viewModel::back) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back)
                    )
                }
            }
        },
        actions = {
            if (destination == AppDestination.Dashboard || destination == AppDestination.Garage) {
                IconButton(onClick = viewModel::openSettings) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = stringResource(R.string.action_settings)
                    )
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

@Preview(showBackground = true)
@Composable
private fun AutoCalendarAppPreview() {
    AutoCalendarTheme {
        AutoCalendarApp(viewModel = AutoCalendarViewModel())
    }
}

@Preview(showBackground = true)
@Composable
private fun TopBarPreview() {
    AutoCalendarTheme {
        TopBar(viewModel = AutoCalendarViewModel())
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomBarPreview() {
    AutoCalendarTheme {
        BottomBar(viewModel = AutoCalendarViewModel())
    }
}
