package com.example.autocalendar.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.autocalendar.R
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.asString
import com.example.autocalendar.ui.components.FormErrorCard
import com.example.autocalendar.ui.components.InfoBanner
import com.example.autocalendar.ui.description
import com.example.autocalendar.ui.displayName
import com.example.autocalendar.ui.theme.AutoCalendarTheme

@Composable
fun AddCarScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
    var brand by rememberSaveable { mutableStateOf("") }
    var model by rememberSaveable { mutableStateOf("") }
    var year by rememberSaveable { mutableStateOf("") }
    var mileage by rememberSaveable { mutableStateOf("") }
    var vin by rememberSaveable { mutableStateOf("") }
    var drivingMode by rememberSaveable { mutableStateOf(DrivingMode.MIXED) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.title_new_car),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        InfoBanner(
            text = stringResource(R.string.add_car_info)
        )

        OutlinedTextField(
            value = brand,
            onValueChange = {
                brand = it
                viewModel.clearCarFormError()
            },
            label = { Text(stringResource(R.string.add_car_brand)) },
            placeholder = { Text(stringResource(R.string.add_car_brand_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = model,
            onValueChange = {
                model = it
                viewModel.clearCarFormError()
            },
            label = { Text(stringResource(R.string.add_car_model)) },
            placeholder = { Text(stringResource(R.string.add_car_model_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = year,
                onValueChange = {
                    year = it.filter(Char::isDigit).take(4)
                    viewModel.clearCarFormError()
                },
                label = { Text(stringResource(R.string.add_car_year)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = mileage,
                onValueChange = {
                    mileage = it.filter(Char::isDigit)
                    viewModel.clearCarFormError()
                },
                label = { Text(stringResource(R.string.add_car_mileage)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = vin,
            onValueChange = {
                vin = it.uppercase().take(17)
                viewModel.clearCarFormError()
            },
            label = { Text(stringResource(R.string.add_car_vin)) },
            supportingText = { Text(stringResource(R.string.add_car_vin_support)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = stringResource(R.string.add_car_driving_mode),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DrivingMode.entries.forEach { mode ->
                FilterChip(
                    selected = mode == drivingMode,
                    onClick = { drivingMode = mode },
                    label = { Text(mode.displayName) }
                )
            }
        }
        Text(
            text = drivingMode.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        viewModel.carFormError?.let { FormErrorCard(text = it.asString()) }

        Button(
            onClick = {
                viewModel.addCar(
                    brand = brand,
                    model = model,
                    yearText = year,
                    mileageText = mileage,
                    vin = vin,
                    drivingMode = drivingMode
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(stringResource(R.string.action_save_car), fontWeight = FontWeight.SemiBold)
        }

        TextButton(
            onClick = viewModel::back,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.action_cancel))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddCarScreenPreview() {
    AutoCalendarTheme {
        AddCarScreen(viewModel = AutoCalendarViewModel())
    }
}
