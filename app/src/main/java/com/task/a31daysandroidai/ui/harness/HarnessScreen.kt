package com.task.a31daysandroidai.ui.harness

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.data.models.EngineChoice
import com.task.a31daysandroidai.data.models.EngineReport
import com.task.a31daysandroidai.data.models.RunResult
import com.task.a31daysandroidai.data.models.TASKS
import com.task.a31daysandroidai.data.models.Where
import com.task.a31daysandroidai.ui.share.shareTextFile
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme

@Composable
fun HarnessScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: HarnessViewModel = viewModel(factory = HarnessViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // A run takes minutes; a sleeping screen would pause the cloud runs and skew the numbers.
    val view = LocalView.current
    DisposableEffect(uiState.running) {
        view.keepScreenOn = uiState.running
        onDispose { view.keepScreenOn = false }
    }

    HarnessContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onCopy = { copyToClipboard(context, uiState.csv) },
        onShare = { shareTextFile(context, uiState.csv, "harness.csv", "text/csv", "Share harness CSV") },
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
private fun HarnessContent(
    uiState: HarnessUiState,
    onEvent: (HarnessEvent) -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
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
        item { EnginesCard(uiState = uiState, onEvent = onEvent) }
        item { RunControls(uiState = uiState, onEvent = onEvent) }
        uiState.error?.let { error ->
            item { Text(error, color = MaterialTheme.colorScheme.error) }
        }
        if (uiState.stopped && !uiState.running) {
            item { Text("Stopped. Nothing from that run was kept.", style = MaterialTheme.typography.bodyMedium) }
        }
        if (uiState.reports.isNotEmpty()) {
            item { ColdStarts(uiState.coldStarts) }
            items(uiState.tables, key = { it.task }) { table -> TaskTableCard(table) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onCopy) { Text("Copy CSV") }
                    OutlinedButton(onClick = onShare) { Text("Share CSV") }
                }
            }
        }
    }
}

@Composable
private fun EnginesCard(uiState: HarnessUiState, onEvent: (HarnessEvent) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Engines", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { onEvent(HarnessEvent.RefreshClicked) }, enabled = !uiState.running) {
                    Text("Refresh")
                }
            }
            uiState.choices.forEach { choice ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = choice.id in uiState.checked,
                        onCheckedChange = { onEvent(HarnessEvent.EngineToggled(choice.id)) },
                        enabled = !uiState.running,
                    )
                    Text(choice.label, modifier = Modifier.weight(1f))
                }
            }
            if (uiState.choices.none { it.where == Where.DEVICE }) {
                Text(
                    "No downloaded models yet: get one on Day 12, then tap Refresh.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                "Plug the phone in, close other apps and let it cool before a run.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RunControls(uiState: HarnessUiState, onEvent: (HarnessEvent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Runs per task", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = { onEvent(HarnessEvent.RunsChanged(-1)) },
                enabled = !uiState.running && uiState.runs > MIN_RUNS,
            ) { Text("−") }
            Text(
                "${uiState.runs}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            OutlinedButton(
                onClick = { onEvent(HarnessEvent.RunsChanged(+1)) },
                enabled = !uiState.running && uiState.runs < MAX_RUNS,
            ) { Text("+") }
        }
        if (uiState.running) {
            uiState.progress?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Button(
                onClick = { onEvent(HarnessEvent.StopClicked) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Stop") }
        } else {
            Button(
                onClick = { onEvent(HarnessEvent.RunClicked) },
                enabled = uiState.canRun,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Run harness") }
        }
    }
}

@Composable
private fun ColdStarts(lines: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Cold start", style = MaterialTheme.typography.titleSmall)
        lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
private fun TaskTableCard(table: TaskTable) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                table.task,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            // Engine names are long, so the table scrolls sideways instead of squashing the cells.
            Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                TableRow(
                    label = "Engine",
                    cells = listOf("First token (med / p90)", "Speed (tok/s)", "Total (med)", "Errors"),
                    best = List(4) { false },
                    header = true,
                )
                table.rows.forEachIndexed { i, row ->
                    TableRow(
                        label = row.engine,
                        cells = listOf(row.firstTokenText, row.speedText, row.totalText, row.errorsText),
                        best = listOf(i in table.bestFirstToken, i in table.bestSpeed, i in table.bestTotal, false),
                    )
                }
            }
        }
    }
}

@Composable
private fun TableRow(label: String, cells: List<String>, best: List<Boolean>, header: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(200.dp).padding(horizontal = 12.dp, vertical = 6.dp),
        )
        cells.forEachIndexed { index, cell ->
            val isBest = best[index]
            Text(
                cell,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isBest || header) FontWeight.Bold else FontWeight.Normal,
                color = if (isBest) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .width(if (index == 0) 170.dp else 120.dp)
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

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard.setPrimaryClip(ClipData.newPlainText("Harness CSV", text))
}

private val previewChoices = listOf(
    EngineChoice("gemma3-1b-it-int4.litertlm", "Device · gemma3-1b-it-int4", Where.DEVICE),
    EngineChoice("cloud", "Cloud · gemini-3.5-flash-lite", Where.CLOUD),
)

private fun previewReport(engine: String, prepareMs: Long, ttft: Long, total: Long, tps: Double, errors: Int) =
    EngineReport(
        engine = engine,
        prepareMs = prepareMs,
        runs = TASKS.flatMap { task ->
            List(5) { i ->
                val failed = i < errors
                RunResult(
                    engine, task.name,
                    ttftMs = if (failed) null else ttft + i * 40,
                    totalMs = total + i * 120,
                    tokensPerSecond = if (failed) null else tps - i,
                    outTokens = 60,
                    error = if (failed) "OfflineException" else null,
                    thermal = 0,
                )
            }
        },
    )

@Preview(showBackground = true)
@Composable
private fun HarnessResultsPreview() {
    _31DaysAndroidAITheme {
        HarnessContent(
            uiState = HarnessUiState(
                choices = previewChoices,
                checked = previewChoices.map { it.id }.toSet(),
                reports = listOf(
                    previewReport("Device · gemma3-1b-it-int4 (GPU)", 3_400, 180, 2_900, 24.3, 0),
                    previewReport("Cloud · gemini-3.5-flash-lite", 0, 620, 1_400, 160.0, 1),
                ),
            ),
            onEvent = {},
            onCopy = {},
            onShare = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HarnessRunningPreview() {
    _31DaysAndroidAITheme {
        HarnessContent(
            uiState = HarnessUiState(
                choices = previewChoices,
                checked = previewChoices.map { it.id }.toSet(),
                running = true,
                progress = "Cloud · gemini-3.5-flash-lite · summary · run 3 of 5",
            ),
            onEvent = {},
            onCopy = {},
            onShare = {},
        )
    }
}
