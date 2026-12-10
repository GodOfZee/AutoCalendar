package com.example.autocalendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.autocalendar.R
import com.example.autocalendar.ui.AutoCalendarViewModel
import com.example.autocalendar.ui.UiMessage
import com.example.autocalendar.ui.components.InfoBanner
import com.example.autocalendar.ui.theme.AutoCalendarTheme

@Composable
fun SettingsScreen(
    viewModel: AutoCalendarViewModel,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(R.string.title_settings),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        SettingsCard(title = stringResource(R.string.settings_account)) {
            ToggleRow(
                title = stringResource(R.string.settings_sync_title),
                subtitle = if (viewModel.syncEnabled) {
                    stringResource(R.string.settings_sync_enabled)
                } else {
                    stringResource(R.string.settings_sync_disabled)
                },
                checked = viewModel.syncEnabled,
                onCheckedChange = viewModel::toggleSync
            )
            InfoBanner(
                text = stringResource(R.string.settings_account_note)
            )
        }

        SettingsCard(title = stringResource(R.string.settings_notifications)) {
            ToggleRow(
                title = stringResource(R.string.settings_push_title),
                subtitle = stringResource(R.string.settings_push_subtitle),
                checked = viewModel.notificationsEnabled,
                onCheckedChange = viewModel::toggleNotifications
            )
            Text(
                text = stringResource(R.string.settings_push_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SettingsCard(title = stringResource(R.string.settings_data)) {
            OutlinedButton(
                onClick = {
                    viewModel.showMessage(UiMessage(R.string.settings_export_pdf_demo))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_export_pdf))
            }
            OutlinedButton(
                onClick = {
                    viewModel.showMessage(UiMessage(R.string.settings_export_csv_demo))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_export_csv))
            }
            OutlinedButton(
                onClick = {
                    viewModel.showMessage(UiMessage(R.string.settings_backup_demo))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_backup))
            }
            OutlinedButton(
                onClick = {
                    viewModel.showMessage(UiMessage(R.string.settings_restore_demo))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_restore))
            }
        }

        SettingsCard(title = stringResource(R.string.settings_demo_data)) {
            Text(
                text = stringResource(R.string.settings_reset_description),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = viewModel::resetDemoData,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.settings_reset_button))
            }
        }

        SettingsCard(title = stringResource(R.string.settings_about)) {
            AboutRow(
                label = stringResource(R.string.settings_about_app),
                value = stringResource(R.string.app_name)
            )
            AboutRow(
                label = stringResource(R.string.settings_about_version),
                value = stringResource(R.string.settings_about_version_value)
            )
            AboutRow(
                label = stringResource(R.string.settings_about_platform),
                value = stringResource(R.string.settings_about_platform_value)
            )
            AboutRow(
                label = stringResource(R.string.settings_about_stack),
                value = stringResource(R.string.settings_about_stack_value)
            )
            AboutRow(
                label = stringResource(R.string.settings_about_lab),
                value = stringResource(R.string.settings_about_lab_value)
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
                text = stringResource(R.string.settings_about_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    AutoCalendarTheme {
        SettingsScreen(viewModel = AutoCalendarViewModel())
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsCardPreview() {
    AutoCalendarTheme {
        SettingsCard(title = stringResource(R.string.settings_notifications)) {
            Text(stringResource(R.string.settings_push_note))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ToggleRowPreview() {
    AutoCalendarTheme {
        ToggleRow(
            title = stringResource(R.string.settings_push_title),
            subtitle = stringResource(R.string.settings_push_subtitle),
            checked = true,
            onCheckedChange = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutRowPreview() {
    AutoCalendarTheme {
        AboutRow(
            label = stringResource(R.string.settings_about_version),
            value = stringResource(R.string.settings_about_version_value)
        )
    }
}
