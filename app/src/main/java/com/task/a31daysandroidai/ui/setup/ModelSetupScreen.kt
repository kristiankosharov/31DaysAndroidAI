package com.task.a31daysandroidai.ui.setup

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.data.models.GEMMA3_1B
import com.task.a31daysandroidai.data.models.GEMMA4_E2B
import com.task.a31daysandroidai.data.models.ModelSpec
import com.task.a31daysandroidai.data.models.ModelState
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme

@Composable
fun ModelSetupScreen(
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: ModelSetupViewModel = viewModel(factory = ModelSetupViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Android 13+: without this permission the download still runs, just without a visible notification.
    var askingFor by remember { mutableStateOf<ModelSpec?>(null) }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        askingFor?.let { viewModel.onEvent(ModelSetupEvent.DownloadClicked(it)) }
        askingFor = null
    }
    val download = { model: ModelSpec ->
        val needsAsking = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsAsking) {
            askingFor = model
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onEvent(ModelSetupEvent.DownloadClicked(model))
        }
    }

    LaunchedEffect(uiState.openChat) {
        if (uiState.openChat) {
            viewModel.onEvent(ModelSetupEvent.ChatOpened)
            onOpenChat()
        }
    }

    ModelSetupContent(
        uiState = uiState,
        onEvent = { if (it is ModelSetupEvent.DownloadClicked) download(it.model) else viewModel.onEvent(it) },
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
fun ModelSetupContent(
    uiState: ModelSetupUiState,
    onEvent: (ModelSetupEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Wi-Fi only", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Switch(checked = uiState.wifiOnly, onCheckedChange = { onEvent(ModelSetupEvent.WifiOnlyChanged(it)) })
                }
                Text(
                    "Applies to every download, including one that's already running.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        uiState.models.forEach { model -> ModelCard(model, uiState, onEvent) }
    }
}

@Composable
private fun ModelCard(model: ModelSpec, uiState: ModelSetupUiState, onEvent: (ModelSetupEvent) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(model.name, style = MaterialTheme.typography.titleMedium)
            when (val state = uiState.stateOf(model)) {
                null -> CircularProgressIndicator(Modifier.size(24.dp))
                ModelState.NotDownloaded -> {
                    Text("This feature needs a ${model.sizeMb} MB AI model. It stays on your phone.")
                    Button(onClick = { onEvent(ModelSetupEvent.DownloadClicked(model)) }) { Text("Download") }
                }
                ModelState.Waiting -> {
                    Text(if (uiState.wifiOnly) "Waiting for Wi-Fi…" else "Waiting for network…")
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    CancelButton(model, onEvent)
                }
                is ModelState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { if (state.totalMb > 0) state.doneMb.toFloat() / state.totalMb else 0f },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("${state.doneMb} of ${state.totalMb} MB")
                    CancelButton(model, onEvent)
                }
                ModelState.Checking -> {
                    Text("Checking the file…")
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                ModelState.Ready -> {
                    val loadingThis = uiState.loading == model
                    Text("On your phone · ${model.sizeMb} MB")
                    Button(
                        onClick = { onEvent(ModelSetupEvent.StartChattingClicked(model)) },
                        enabled = uiState.loading == null,
                    ) {
                        Text(if (loadingThis) "Loading the model…" else "Start chatting")
                    }
                    if (loadingThis) LinearProgressIndicator(Modifier.fillMaxWidth())
                    uiState.loadError?.takeIf { it.model == model }?.let {
                        Text(it.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is ModelState.Failed -> {
                    Text(state.reason, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { onEvent(ModelSetupEvent.DownloadClicked(model)) }) { Text("Try again") }
                }
            }
        }
    }
}

@Composable
private fun CancelButton(model: ModelSpec, onEvent: (ModelSetupEvent) -> Unit) {
    OutlinedButton(onClick = { onEvent(ModelSetupEvent.CancelClicked(model)) }) { Text("Cancel") }
}

@Preview(showBackground = true)
@Composable
private fun ModelSetupNotDownloadedPreview() {
    _31DaysAndroidAITheme {
        ModelSetupContent(
            uiState = ModelSetupUiState(
                states = mapOf(GEMMA3_1B.fileName to ModelState.Ready, GEMMA4_E2B.fileName to ModelState.NotDownloaded),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ModelSetupDownloadingPreview() {
    _31DaysAndroidAITheme {
        ModelSetupContent(
            uiState = ModelSetupUiState(
                states = mapOf(
                    GEMMA3_1B.fileName to ModelState.Downloading(312, 584),
                    GEMMA4_E2B.fileName to ModelState.Waiting,
                ),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ModelSetupFailedPreview() {
    _31DaysAndroidAITheme {
        ModelSetupContent(
            uiState = ModelSetupUiState(
                states = mapOf(
                    GEMMA3_1B.fileName to ModelState.Checking,
                    GEMMA4_E2B.fileName to ModelState.Failed("The file was damaged. Try again."),
                ),
            ),
            onEvent = {},
        )
    }
}
