package com.task.a31daysandroidai.ui.bench

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.data.models.Bench
import com.task.a31daysandroidai.data.models.ModelFile
import com.task.a31daysandroidai.data.models.PROBES
import com.task.a31daysandroidai.data.models.ProbeResult
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme
import java.io.File

@Composable
fun ModelBenchScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: ModelBenchViewModel = viewModel(factory = ModelBenchViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    ModelBenchContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onCopy = { copyToClipboard(context, uiState.copyText) },
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
private fun ModelBenchContent(
    uiState: ModelBenchUiState,
    onEvent: (ModelBenchEvent) -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            FilesCard(uiState = uiState, onEvent = onEvent)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onEvent(ModelBenchEvent.RunClicked) },
                    enabled = uiState.canRun,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (uiState.running) "Running…" else "Run bench")
                }
                uiState.progress?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
        if (uiState.columns.isNotEmpty()) {
            item {
                ResultsTable(uiState = uiState)
            }
            uiState.verdict?.let { verdict ->
                item {
                    Text(verdict, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
            item {
                OutlinedButton(onClick = onCopy, enabled = !uiState.running) { Text("Copy results") }
            }
            val failures = uiState.columns.filterIsInstance<BenchColumn.Done>()
                .flatMap { col -> col.bench.probes.filterNot { it.passed }.map { col.name to it } }
            if (failures.isNotEmpty()) {
                item {
                    Text(
                        "Failed probes: keyword checks are rough, so read each answer yourself.",
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                items(failures) { (model, result) -> FailureCard(model, result) }
            }
        }
    }
}

@Composable
private fun FilesCard(uiState: ModelBenchUiState, onEvent: (ModelBenchEvent) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Models on this phone", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { onEvent(ModelBenchEvent.RefreshClicked) }, enabled = !uiState.running) {
                    Text("Refresh")
                }
            }
            uiState.files.forEach { file ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = file.name in uiState.checked,
                        onCheckedChange = { onEvent(ModelBenchEvent.FileToggled(file.name)) },
                        enabled = !uiState.running,
                    )
                    Text(file.name, modifier = Modifier.weight(1f))
                    Text("${file.sizeMb} MB", style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (uiState.adbCommands.isNotEmpty()) {
                Text(
                    "Push two .litertlm models to compare (the same model at two quantizations is best), then tap Refresh:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SelectionContainer {
                        Text(
                            text = uiState.adbCommands.joinToString("\n"),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultsTable(uiState: ModelBenchUiState) {
    // Wide model names would squash the cells, so the table scrolls sideways instead.
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            TableRow(label = "", cells = uiState.columns.map { it.name }, best = emptySet(), header = true)
            uiState.table.forEach { row -> TableRow(row.label, row.cells, row.best) }
        }
    }
}

@Composable
private fun TableRow(label: String, cells: List<String>, best: Set<Int>, header: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(128.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        )
        cells.forEachIndexed { index, cell ->
            val isBest = index in best
            Text(
                cell,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isBest || header) FontWeight.Bold else FontWeight.Normal,
                color = if (isBest) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .width(140.dp)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .background(
                        if (isBest) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        RoundedCornerShape(6.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun FailureCard(model: String, result: ProbeResult) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(model, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(result.probe.question, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Expected: ${result.probe.mustContain.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Answer: ${result.answer.ifEmpty { "(empty)" }}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard.setPrimaryClip(ClipData.newPlainText("Model bench", text))
}

private fun previewBench(name: String, mb: Long, passed: Int, speed: Double, ram: Int, loadMs: Long) = Bench(
    name = name,
    fileMb = mb,
    loadMs = loadMs,
    ramMb = ram,
    probes = PROBES.mapIndexed { i, p -> ProbeResult(p, if (i < passed) "ok" else "Androidd", i < passed) },
    tokensPerSecond = speed,
    backend = "GPU",
)

@Preview(showBackground = true)
@Composable
private fun ModelBenchResultsPreview() {
    _31DaysAndroidAITheme {
        ModelBenchContent(
            uiState = ModelBenchUiState(
                folder = "/sdcard/Android/data/com.task.a31daysandroidai/files",
                files = listOf(
                    ModelFile(File("gemma3-1b-it-int4.litertlm"), 584),
                    ModelFile(File("gemma-4-E2B-it.litertlm"), 2588),
                ),
                checked = setOf("gemma3-1b-it-int4.litertlm", "gemma-4-E2B-it.litertlm"),
                columns = listOf(
                    BenchColumn.Done(previewBench("gemma3-1b-it-int4.litertlm", 584, 7, 24.3, 710, 3_400)),
                    BenchColumn.Done(previewBench("gemma-4-E2B-it.litertlm", 2588, 8, 11.8, 2_640, 9_100)),
                ),
            ),
            onEvent = {},
            onCopy = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ModelBenchEmptyPreview() {
    _31DaysAndroidAITheme {
        ModelBenchContent(
            uiState = ModelBenchUiState(
                folder = "/sdcard/Android/data/com.task.a31daysandroidai/files",
                files = listOf(ModelFile(File("gemma3-1b-it-int4.litertlm"), 584)),
                checked = setOf("gemma3-1b-it-int4.litertlm"),
            ),
            onEvent = {},
            onCopy = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ModelBenchRunningPreview() {
    _31DaysAndroidAITheme {
        ModelBenchContent(
            uiState = ModelBenchUiState(
                files = listOf(
                    ModelFile(File("gemma3-1b-it-int4.litertlm"), 584),
                    ModelFile(File("gemma-4-E2B-it.litertlm"), 2588),
                ),
                checked = setOf("gemma3-1b-it-int4.litertlm", "gemma-4-E2B-it.litertlm"),
                running = true,
                progress = "Benching gemma-4-E2B-it.litertlm… probe 3 of 8",
                columns = listOf(BenchColumn.Failed("gemma3-1b-it-int4.litertlm", 584, "Out of memory")),
            ),
            onEvent = {},
            onCopy = {},
        )
    }
}
