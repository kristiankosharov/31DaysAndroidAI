package com.task.a31daysandroidai.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.R
import com.task.a31daysandroidai.data.models.CloudPolicy
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme

@Composable
fun SettingsScreen(
    onOpenRouteLog: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsContent(uiState, viewModel::onEvent, onOpenRouteLog, modifier, contentPadding)
}

@Composable
fun SettingsContent(
    uiState: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onOpenRouteLog: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Use the cloud", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Applies to every feature that calls Gemini. Private requests always stay on this phone.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Column(Modifier.selectableGroup()) {
                    CloudPolicy.entries.forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .selectable(
                                    selected = uiState.policy == option,
                                    onClick = { onEvent(SettingsEvent.PolicySelected(option)) },
                                    role = Role.RadioButton,
                                ),
                        ) {
                            RadioButton(selected = uiState.policy == option, onClick = null)
                            Column(Modifier.padding(start = 16.dp)) {
                                Text(option.label, style = MaterialTheme.typography.bodyLarge)
                                Text(option.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = uiState.downloadWifiOnly,
                        onValueChange = { onEvent(SettingsEvent.DownloadWifiOnlyChanged(it)) },
                        role = Role.Switch,
                    )
                    .padding(16.dp),
            ) {
                Column(Modifier.weight(1f).padding(end = 16.dp)) {
                    Text("Download on Wi-Fi only", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "The on-device model is hundreds of MB. A download in progress restarts with the new rule " +
                            "and keeps the bytes it has.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Switch(checked = uiState.downloadWifiOnly, onCheckedChange = null)
            }
        }

        Card(Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenRouteLog).heightIn(min = 64.dp).padding(16.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Route log", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Where each answer came from, and why · ${uiState.decisionCount} of the last 50",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    _31DaysAndroidAITheme {
        SettingsContent(SettingsUiState(decisionCount = 7), onEvent = {}, onOpenRouteLog = {})
    }
}
