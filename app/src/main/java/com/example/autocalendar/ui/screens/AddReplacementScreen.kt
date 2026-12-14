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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.autocalendar.model.Fluid
import com.example.autocalendar.model.formatKm
import com.example.autocalendar.model.formatRu
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.components.FormErrorCard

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
    var specText by rememberSaveable { mutableStateOf("") }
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
            text = "Новая замена",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "${car.displayName}. После сохранения прогноз ресурса пересчитается " +
                "с учётом пробега и даты.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (fluids.size > 1) {
            Text(
                text = "Жидкость",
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
                text = "Предыдущая замена: ${selectedFluid.lastReplacedAt.formatRu()}, " +
                    "${selectedFluid.lastReplacedMileageKm.formatKm()}. " +
                    "Интервал: ${selectedFluid.intervalKm.formatKm()} / " +
                    "${selectedFluid.intervalMonths} мес.",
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
            label = { Text("Дата замены") },
            supportingText = { Text("Формат ДД.ММ.ГГГГ") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = mileageText,
            onValueChange = {
                mileageText = it.filter(Char::isDigit)
                viewModel.clearFormError()
            },
            label = { Text("Пробег, км") },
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
            label = { Text("Стоимость, ₽") },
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
            label = { Text("Бренд жидкости") },
            placeholder = { Text(selectedFluid?.brand ?: "Например, Mobil 1") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = specText,
            onValueChange = {
                specText = it
                viewModel.clearFormError()
            },
            label = { Text("Вязкость / спецификация") },
            placeholder = { Text(selectedFluid?.spec ?: "Например, 5W-30 API SP") },
            supportingText = { Text("Подсказка: значение из предыдущей замены") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            label = { Text("Комментарий") },
            placeholder = { Text("Сервис, артикул, особенности") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        viewModel.formError?.let { FormErrorCard(text = it) }

        Button(
            onClick = {
                val fluidId = selectedFluidId ?: return@Button
                viewModel.addReplacement(
                    fluidId = fluidId,
                    dateText = dateText,
                    mileageText = mileageText,
                    costText = costText,
                    brand = brandText,
                    spec = specText,
                    note = noteText
                )
            },
            enabled = selectedFluidId != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Сохранить замену", fontWeight = FontWeight.SemiBold)
        }

        TextButton(
            onClick = viewModel::back,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Отмена")
        }
    }
}
