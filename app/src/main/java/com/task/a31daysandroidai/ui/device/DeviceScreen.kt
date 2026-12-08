package com.task.a31daysandroidai.ui.device

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.data.models.DeviceFacts
import com.task.a31daysandroidai.data.models.NanoStatus
import com.task.a31daysandroidai.data.models.Fit
import com.task.a31daysandroidai.data.models.LocalModel
import com.task.a31daysandroidai.data.models.ModelFit
import com.task.a31daysandroidai.ui.share.saveToCache
import com.task.a31daysandroidai.ui.share.shareImage
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DeviceScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: DeviceViewModel = viewModel(factory = DeviceViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DeviceContent(uiState = uiState, modifier = modifier.padding(contentPadding))
}

@Composable
private fun DeviceContent(uiState: DeviceUiState, modifier: Modifier = Modifier) {
    val facts = uiState.facts
    if (facts == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HeaderCard(facts)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile("Total RAM", facts.totalRamGb, Modifier.weight(1f))
            StatTile("Free RAM", facts.freeRamGb, Modifier.weight(1f))
            StatTile("Free storage", facts.freeStorageGb, Modifier.weight(1f))
        }

        NanoBadge(
            status = uiState.nano,
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            size = 140.dp,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Local models", style = MaterialTheme.typography.titleMedium)
        uiState.models.forEach { ModelRow(it) }

        Text(
            text = "Rule of thumb: model + KV cache ≈ 1.3 × file size; one app should use at most about a third of RAM.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("Your report card", style = MaterialTheme.typography.titleMedium)
        ShareableReport(uiState)
    }
}

@Composable
private fun HeaderCard(facts: DeviceFacts) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(facts.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Chip: ${facts.chip}", style = MaterialTheme.typography.bodyMedium)
            Text("Android API ${facts.android}", style = MaterialTheme.typography.bodyMedium)
            if (facts.lowRam) {
                Text("Android flags this as a low-RAM device", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun StatTile(label: String, gb: Double, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(12.dp)) {
            Text("%.1f GB".format(gb), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ModelRow(item: ModelFit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.model.name, style = MaterialTheme.typography.titleMedium)
                Text("%.2f GB file".format(item.model.fileGb), style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Measured: ${item.model.measured}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(shape = RoundedCornerShape(50), color = fitColor(item.fit)) {
                Text(
                    fitLabel(item.fit),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ShareableReport(uiState: DeviceUiState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var shareError by remember { mutableStateOf<String?>(null) }

    DeviceReportCard(
        phoneName = uiState.facts?.name.orEmpty(),
        nano = uiState.nano,
        biggestFit = uiState.biggestFit,
        // Record only the card into a layer we can turn into a bitmap, then draw it as usual.
        modifier = Modifier.drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
        },
    )

    FilledTonalButton(
        onClick = {
            shareError = null
            scope.launch {
                try {
                    val bitmap = layer.toImageBitmap().asAndroidBitmap()
                    val uri = withContext(Dispatchers.IO) { saveToCache(context, bitmap, fileName = "device_report.png") }
                    shareImage(context, uri, chooserTitle = "Share your report card")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    shareError = e.message ?: e.javaClass.simpleName
                }
            }
        },
        // Wait for the Nano check so the image never shows a spinner.
        enabled = !uiState.isCheckingNano,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Share")
    }

    shareError?.let {
        Text("Couldn't share: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun DeviceContentPreview() {
    val facts = DeviceFacts("Google Pixel 9a", "Google Tensor G4", 36, 8.0, 3.1, 64.2, lowRam = false)
    _31DaysAndroidAITheme {
        DeviceContent(
            DeviceUiState(
                facts = facts,
                nano = NanoStatus.DOWNLOADABLE,
                models = listOf(
                    ModelFit(LocalModel("FunctionGemma 270M", 0.29, "not published"), Fit.FITS),
                    ModelFit(LocalModel("Gemma 3 1B", 1.0, "33 tokens/s, Galaxy S24 Ultra CPU"), Fit.FITS),
                    ModelFit(LocalModel("Gemma 4 E2B", 2.58, "47 tokens/s, Galaxy S26 Ultra CPU"), Fit.TIGHT),
                    ModelFit(LocalModel("Gemma 4 E4B", 3.65, "18 tokens/s, Galaxy S26 Ultra CPU"), Fit.NO_ROOM),
                ),
            )
        )
    }
}
