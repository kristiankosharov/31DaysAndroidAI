package com.task.a31daysandroidai.ui.sampling

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.data.models.RankedWord
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme
import java.util.Locale
import kotlin.math.roundToInt

private const val RESULTS_FADE_MS = 300

@Composable
fun SamplingScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: SamplingViewModel = viewModel(factory = SamplingViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SamplingContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier.padding(contentPadding),
    )
}

@Composable
private fun SamplingContent(
    uiState: SamplingUiState,
    onEvent: (SamplingEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    // Bring the results into view as soon as a pick run finishes.
    LaunchedEffect(uiState.pickedWords) {
        if (uiState.pickedWords.isNotEmpty()) {
            withFrameNanos { } // let the new card be measured first, so maxValue includes it
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "The best thing about Android is that it's ___",
            style = MaterialTheme.typography.titleLarge,
        )

        SettingSlider(
            label = "Temperature",
            valueText = String.format(Locale.US, "%.2f", uiState.temperature),
            value = uiState.temperature.toFloat(),
            onValueChange = { onEvent(SamplingEvent.TemperatureChanged(it.toDouble())) },
            range = 0.1f..2.0f,
        )
        SettingSlider(
            label = "Top-K",
            valueText = uiState.topK.toString(),
            value = uiState.topK.toFloat(),
            onValueChange = { onEvent(SamplingEvent.TopKChanged(it.roundToInt())) },
            range = 1f..6f,
            steps = 4, // 1, 2, 3, 4, 5, 6
        )
        SettingSlider(
            label = "Top-P",
            valueText = String.format(Locale.US, "%.2f", uiState.topP),
            value = uiState.topP.toFloat(),
            onValueChange = { onEvent(SamplingEvent.TopPChanged(it.toDouble())) },
            range = 0.1f..1.0f,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.words.forEach { row ->
                WordBar(row)
            }
        }

        Button(onClick = { onEvent(SamplingEvent.PickWordsClicked()) }, modifier = Modifier.fillMaxWidth()) {
            Text("Pick 20 words")
        }

        // AnimatedContent keeps drawing the old picks while they fade, even though the
        // ViewModel already cleared them on the first slider move.
        AnimatedContent(
            targetState = uiState.pickedWords,
            transitionSpec = {
                if (targetState.isEmpty()) {
                    // Slider moved: fade the results out, then collapse the space they used.
                    fadeIn(snap()) togetherWith fadeOut(tween(RESULTS_FADE_MS)) using
                        SizeTransform(clip = false) { _, _ -> tween(200, delayMillis = RESULTS_FADE_MS) }
                } else {
                    // New picks: take the full size at once (so we can scroll to it) and fade in.
                    fadeIn(tween(RESULTS_FADE_MS)) togetherWith fadeOut(tween(150)) using
                        SizeTransform(clip = false) { _, _ -> snap() }
                }
            },
            label = "pick results",
        ) { pickedWords ->
            if (pickedWords.isNotEmpty()) PickResults(pickedWords)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickResults(pickedWords: List<String>) {
    val colors = MaterialTheme.colorScheme
    val pickCounts = pickedWords.countPicks()
    val total = pickedWords.size
    val maxCount = pickCounts.first().second

    Card(
        colors = CardDefaults.cardColors(containerColor = colors.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Results: $total picks",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.onSecondaryContainer,
            )

            pickCounts.forEach { (word, count) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = word,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSecondaryContainer,
                        modifier = Modifier.width(96.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surface),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(count.toFloat() / maxCount)
                                .background(colors.primary),
                        )
                    }
                    Text(
                        text = "$count×",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSecondaryContainer,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(48.dp),
                    )
                }
            }

            Text(
                text = "In order picked",
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSecondaryContainer,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                pickedWords.forEach { word ->
                    Text(
                        text = word,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primary)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(valueText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range, steps = steps)
    }
}

@Composable
private fun WordBar(row: RankedWord) {
    val colors = MaterialTheme.colorScheme
    val textColor = if (row.kept) colors.onSurface else colors.onSurface.copy(alpha = 0.38f)
    val barColor = if (row.kept) colors.primary else colors.onSurface.copy(alpha = 0.2f)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = row.word,
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(88.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(row.probability.toFloat())
                    .background(barColor),
            )
        }
        Text(
            text = String.format(Locale.US, "%.1f%%", row.probability * 100),
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(56.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SamplingContentPreview() {
    _31DaysAndroidAITheme {
        SamplingContent(
            uiState = SamplingUiState(
                topK = 3,
                words = listOf(
                    RankedWord("flexible", 0.44, true),
                    RankedWord("open", 0.30, true),
                    RankedWord("fun", 0.16, true),
                    RankedWord("everywhere", 0.07, false),
                    RankedWord("chaotic", 0.03, false),
                    RankedWord("purple", 0.01, false),
                ),
                pickedWords = List(11) { "flexible" } + List(6) { "open" } + List(3) { "fun" },
            ),
            onEvent = {},
        )
    }
}
