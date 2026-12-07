package com.task.a31daysandroidai.ui.roast

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.data.models.Roast
import com.task.a31daysandroidai.data.models.Style
import com.task.a31daysandroidai.ui.common.ErrorCard
import com.task.a31daysandroidai.ui.share.saveToCache
import com.task.a31daysandroidai.ui.share.shareImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val styleLabels = mapOf(
    Style.PLAIN to "Plain",
    Style.PERSONA to "Persona",
    Style.EXAMPLES to "Persona + examples",
)

@Composable
fun RoastScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: RoastViewModel = viewModel(factory = RoastViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RoastContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        modifier = modifier.padding(contentPadding),
    )
}

@Composable
private fun RoastContent(
    uiState: RoastUiState,
    onEvent: (RoastEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val roast = uiState.roast

    // Bring the result into view when it lands.
    LaunchedEffect(roast) {
        if (roast != null) {
            withFrameNanos { }
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = uiState.code,
            onValueChange = { onEvent(RoastEvent.CodeChanged(it)) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Paste your Kotlin code") },
            textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            minLines = 6,
            maxLines = 14,
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Style.entries.forEach { style ->
                FilterChip(
                    selected = uiState.style == style,
                    onClick = { onEvent(RoastEvent.StyleSelected(style)) },
                    label = { Text(styleLabels.getValue(style)) },
                )
            }
        }

        Button(
            onClick = { onEvent(RoastEvent.RoastClicked) },
            enabled = uiState.canRoast,
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) {
            if (uiState.isStreaming) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
            } else {
                Text("Roast me 🔥", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }

        uiState.error?.let { ErrorCard(message = it, onRetry = { onEvent(RoastEvent.RetryClicked) }) }

        when {
            roast != null -> ShareableRoast(code = uiState.roastedCode, roast = roast)
            uiState.reply.isNotEmpty() -> PlainReply(uiState.reply)
        }
    }
}

@Composable
private fun ShareableRoast(code: String, roast: Roast) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var shareError by remember { mutableStateOf<String?>(null) }

    // Counts up from 0 every time a new roast arrives.
    val score = remember(roast) { Animatable(0f) }
    LaunchedEffect(roast) {
        score.animateTo(roast.score.toFloat(), tween(durationMillis = 1200, easing = FastOutSlowInEasing))
    }

    RoastCard(
        code = code,
        roast = roast,
        displayedScore = score.value.roundToInt(),
        // Record the card into a layer we can turn into a bitmap, then draw it as usual.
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
                    val uri = withContext(Dispatchers.IO) { saveToCache(context, bitmap, fileName = "roast.png") }
                    shareImage(context, uri, chooserTitle = "Share your roast")
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    shareError = e.message ?: e.javaClass.simpleName
                }
            }
        },
        // Wait for the count-up so the image shows the real score.
        enabled = !score.isRunning,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Share")
    }

    shareError?.let { ErrorText("Couldn't share: $it") }
}

@Composable
private fun PlainReply(text: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(text = text, modifier = Modifier.padding(16.dp))
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text = text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}
