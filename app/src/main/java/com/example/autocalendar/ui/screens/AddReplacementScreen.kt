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
import androidx.compose.runtime.LaunchedEffect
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
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.formatRu
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.asString
import com.example.autocalendar.ui.components.FormErrorCard
import com.example.autocalendar.ui.displayName
import com.example.autocalendar.ui.formatKm
import com.example.autocalendar.ui.theme.AutoCalendarTheme

@Composable
fun AddReplacementScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
    val car = viewModel.selectedCar
    val fluids = car.fluids

    var selectedFluidId by rememberSaveable {
        mutableStateOf(viewModel.selectedFluidId ?: fluids.firstOrNull()?.id)
    }
    val selectedFluid: Fluid? = fluids.firstOrNull { it.id == selectedFluidId }

    var dateText by rememberSaveable { mutableStateOf(viewModel.todayDate.formatRu()) }
    var mileageText by rememberSaveable { mutableStateOf(car.mileageKm.toString()) }
    var costText by rememberSaveable { mutableStateOf("") }
    var brandText by rememberSaveable { mutableStateOf("") }
    var noteText by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(selectedFluidId) {
        viewModel.clearFormError()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.title_new_replacement),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.add_replacement_subtitle, car.displayName),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (fluids.size > 1) {
            Text(
                text = stringResource(R.string.add_replacement_fluid),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                fluids.forEach { fluid ->
                    FilterChip(
                        selected = fluid.id == selectedFluidId,
                        onClick = { selectedFluidId = fluid.id },
                        label = { Text(fluid.type.displayName) }
                    )
                }
            }
        }

        if (selectedFluid != null) {
            Text(
                text = stringResource(
                    R.string.add_replacement_previous,
                    selectedFluid.lastReplacedAt.formatRu(),
                    selectedFluid.lastReplacedMileageKm.formatKm(),
                    selectedFluid.intervalKm.formatKm(),
                    selectedFluid.intervalMonths
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedTextField(
            value = dateText,
            onValueChange = {
                dateText = it
                viewModel.clearFormError()
            },
            label = { Text(stringResource(R.string.add_replacement_date)) },
            supportingText = { Text(stringResource(R.string.add_replacement_date_support)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = mileageText,
            onValueChange = {
                mileageText = it.filter(Char::isDigit)
                viewModel.clearFormError()
            },
            label = { Text(stringResource(R.string.add_car_mileage)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = costText,
            onValueChange = {
                costText = it.filter(Char::isDigit)
                viewModel.clearFormError()
            },
            label = { Text(stringResource(R.string.add_replacement_cost)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = brandText,
            onValueChange = {
                brandText = it
                viewModel.clearFormError()
            },
            label = { Text(stringResource(R.string.add_replacement_brand)) },
            placeholder = {
                Text(selectedFluid?.brand ?: stringResource(R.string.add_replacement_brand_placeholder))
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text(stringResource(R.string.add_replacement_note)) },
            placeholder = { Text(stringResource(R.string.add_replacement_note_placeholder)) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        viewModel.formError?.let { FormErrorCard(text = it.asString()) }

        Button(
            onClick = {
                val fluidId = selectedFluidId ?: return@Button
                viewModel.addReplacement(
                    fluidId = fluidId,
                    dateText = dateText,
                    mileageText = mileageText,
                    costText = costText,
                    brand = brandText,
                    note = noteText
                )
            },
            enabled = selectedFluidId != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(stringResource(R.string.action_save_replacement), fontWeight = FontWeight.SemiBold)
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
private fun AddReplacementScreenPreview() {
    val viewModel = AutoCalendarViewModel().apply { openAddReplacement() }
    AutoCalendarTheme {
        AddReplacementScreen(viewModel = viewModel)
    }
}
