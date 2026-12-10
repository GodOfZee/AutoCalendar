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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.autocalendar.model.DrivingMode
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.FormErrorCard
import com.example.autocalendar.ui.components.InfoBanner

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
            text = "Новый автомобиль",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        InfoBanner(
            text = "Для автомобиля создаётся базовый набор жидкостей с типовыми интервалами. " +
                "После сохранения откройте карточку жидкости и уточните бренд, спецификацию и регламент."
        )

        OutlinedTextField(
            value = brand,
            onValueChange = {
                brand = it
                viewModel.clearCarFormError()
            },
            label = { Text("Марка") },
            placeholder = { Text("Например, Toyota") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = model,
            onValueChange = {
                model = it
                viewModel.clearCarFormError()
            },
            label = { Text("Модель") },
            placeholder = { Text("Например, Camry") },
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
                label = { Text("Год выпуска") },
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
                label = { Text("Пробег, км") },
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
            label = { Text("VIN (необязательно)") },
            supportingText = { Text("17 символов или оставьте пустым") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "Стиль эксплуатации",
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

        viewModel.carFormError?.let { FormErrorCard(text = it) }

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
            Text("Сохранить автомобиль", fontWeight = FontWeight.SemiBold)
        }

        TextButton(
            onClick = viewModel::back,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Отмена")
        }
    }
}
