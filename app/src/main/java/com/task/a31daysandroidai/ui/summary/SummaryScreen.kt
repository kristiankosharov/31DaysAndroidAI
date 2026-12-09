package com.task.a31daysandroidai.ui.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.data.models.NanoState
import com.task.a31daysandroidai.data.models.ON_DEVICE_TOKEN_LIMIT
import com.task.a31daysandroidai.data.models.SummaryPart
import com.task.a31daysandroidai.data.models.estimateTokens
import com.task.a31daysandroidai.ui.common.ErrorCard
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme
import java.util.Locale

private val OnDeviceGreen = Color(0xFF2E9E4F)
private val CloudBlue = Color(0xFF1E88E5)

@Composable
fun SummaryScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: SummaryViewModel = viewModel(factory = SummaryViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SummaryContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
            .imePadding(),
    )
}

@Composable
private fun SummaryContent(
    uiState: SummaryUiState,
    onEvent: (SummaryEvent) -> Unit,
    modifier: Modifier = Modifier,
    initialText: String = "",
) {
    var text by rememberSaveable { mutableStateOf(initialText) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        NanoStatusChip(uiState.nano)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Allow cloud when needed", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(
                checked = uiState.cloudAllowed,
                onCheckedChange = { onEvent(SummaryEvent.CloudToggled(it)) },
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Article") },
                placeholder = { Text("Paste a few paragraphs…") },
                minLines = 6,
                maxLines = 12,
                modifier = Modifier.fillMaxWidth(),
            )
            InputCounter(text)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onEvent(SummaryEvent.SummariseClicked(text)) },
                enabled = !uiState.isRunning && text.isNotBlank(),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) { Text("Summarise") }
            if (uiState.isRunning) {
                OutlinedButton(
                    onClick = { onEvent(SummaryEvent.CancelClicked) },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Cancel") }
            }
        }

        uiState.blocked?.let { BlockedCard(it) }
        uiState.answer?.let { AnswerCard(it) }
        uiState.error?.let {
            ErrorCard(message = it, onRetry = { onEvent(SummaryEvent.RetryClicked) })
        }
    }
}

@Composable
private fun NanoStatusChip(nano: NanoState) {
    val (label, color) = when (nano) {
        NanoState.Checking -> "Checking for Gemini Nano…" to MaterialTheme.colorScheme.onSurfaceVariant
        is NanoState.Downloading -> "Downloading Gemini Nano… ${(nano.progress * 100).toInt()}%" to CloudBlue
        NanoState.Ready -> "Gemini Nano ready" to OnDeviceGreen
        NanoState.Unavailable -> "No Gemini Nano on this phone" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
        contentColor = color,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (nano == NanoState.Checking) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = color)
                }
                Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
            if (nano is NanoState.Downloading) {
                LinearProgressIndicator(
                    progress = { nano.progress },
                    color = color,
                    modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun InputCounter(text: String) {
    val tokens = estimateTokens(text)
    val tooLong = tokens > ON_DEVICE_TOKEN_LIMIT
    val color = if (tooLong) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
        Text(
            "${text.length} characters · ≈ $tokens tokens",
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.weight(1f),
        )
        if (tooLong) {
            Text("Will use the cloud", style = MaterialTheme.typography.labelMedium, color = color)
        }
    }
}

@Composable
private fun BlockedCard(reason: String) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(reason, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun AnswerCard(answer: SummaryAnswer) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                answer.source?.let {
                    Text(
                        it.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (it.onDevice) OnDeviceGreen else CloudBlue,
                    )
                }
                when {
                    answer.bullets.isNotEmpty() -> answer.bullets.forEach { Bullet(it) }
                    answer.isRunning -> Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Summarising…")
                    }
                    answer.cancelled -> MetaText("Cancelled")
                    else -> MetaText("No summary")
                }
            }
        }
        MetaText(timingLabel(answer), modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun Bullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("•", style = MaterialTheme.typography.bodyLarge)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun MetaText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

private fun timingLabel(answer: SummaryAnswer): String {
    val first = answer.firstWordsMs?.let { "${String.format(Locale.US, "%,d", it)} ms" } ?: "–"
    val done = answer.doneMs?.let { "${String.format(Locale.US, "%,d", it)} ms" } ?: "…"
    val suffix = if (answer.cancelled) " (cancelled)" else ""
    return "First words in $first · done in $done$suffix"
}

@Preview(showBackground = true)
@Composable
private fun SummaryOnDevicePreview() {
    _31DaysAndroidAITheme {
        SummaryContent(
            uiState = SummaryUiState(
                nano = NanoState.Ready,
                answer = SummaryAnswer(
                    source = SummaryPart.Source("On this phone · Gemini Nano", onDevice = true),
                    text = "* The city opened its first night bus line.\n* It runs every 20 minutes.\n* Tickets cost",
                    firstWordsMs = 412,
                ),
            ),
            onEvent = {},
            initialText = "A long article…".repeat(40),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SummaryDownloadingPreview() {
    _31DaysAndroidAITheme {
        SummaryContent(
            uiState = SummaryUiState(
                nano = NanoState.Downloading(0.42f),
                answer = SummaryAnswer(
                    source = SummaryPart.Source("Cloud · Gemini Nano isn't available on this phone", onDevice = false),
                    text = "* One\n* Two\n* Three",
                    firstWordsMs = 830,
                    doneMs = 2140,
                    isRunning = false,
                ),
            ),
            onEvent = {},
        )
    }
}
