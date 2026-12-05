package com.task.a31daysandroidai.ui.interview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.task.a31daysandroidai.data.interview.InterviewResult
import com.task.a31daysandroidai.data.logging.AiLog
import com.task.a31daysandroidai.ui.share.saveToCache
import com.task.a31daysandroidai.ui.share.shareImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ScorecardScreen(
    topic: String,
    level: String,
    full: InterviewResult?,
    lastThree: InterviewResult?,
    onNewInterview: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val layer = rememberGraphicsLayer()
    var shareError by remember { mutableStateOf<String?>(null) }

    val target = full?.scorecard?.score
    val score = remember(full) { Animatable(0f) }
    LaunchedEffect(full) {
        if (target != null) score.animateTo(target.toFloat(), tween(1400, easing = FastOutSlowInEasing))
    }

    Column(modifier.fillMaxSize().padding(16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // Only this column goes into the shared image, buttons excluded.
            Column(
                modifier = Modifier
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawLayer(layer)
                    }
                    .background(MaterialTheme.colorScheme.background),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "$topic · $level",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ScoreHeader(displayed = if (target == null) null else score.value.roundToInt())
                }

                val card = full?.scorecard
                if (card != null) {
                    AccentCard("Strongest answer", card.strongest, accent = MaterialTheme.colorScheme.primary)
                    AccentCard("Weakest answer", card.weakest, accent = MaterialTheme.colorScheme.error)
                    AccentCard("Study next", card.studyNext, accent = MaterialTheme.colorScheme.secondary)
                } else if (full != null) {
                    // The labels were missing, so show what the model actually said.
                    AccentCard("Interviewer's reply", full.reply, accent = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Text(
                    "Same interview, two memories",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompareCard("Full memory", full, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    CompareCard("Last 3 turns", lastThree, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                }
                lastThree?.takeIf { it.scorecard == null }?.let {
                    AccentCard("Last 3 turns reply", it.reply, accent = MaterialTheme.colorScheme.secondary)
                }

                Text(
                    "Interviewed by my own AI app · #31DaysOfAndroidAI",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
            shareError?.let {
                Text("Couldn't share: $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 12.dp)) {
            Button(
                onClick = {
                    shareError = null
                    scope.launch {
                        try {
                            val bitmap = layer.toImageBitmap().asAndroidBitmap()
                            val uri = withContext(Dispatchers.IO) { saveToCache(context, bitmap, fileName = "scorecard.png") }
                            AiLog.step("Interview", "Sharing scorecard image ${bitmap.width}x${bitmap.height}")
                            shareImage(context, uri, chooserTitle = "Share your scorecard")
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            AiLog.error("Interview/Share", e)
                            shareError = e.message ?: e.javaClass.simpleName
                        }
                    }
                },
                // Wait for the count-up so the image shows the real score.
                enabled = !score.isRunning && full != null,
                shape = CardShape,
                modifier = Modifier.weight(1f).height(54.dp),
            ) { Text("Share", fontSize = 17.sp, fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = onNewInterview,
                shape = CardShape,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f).height(54.dp),
            ) { Text("New interview", fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
        }
    }
}

/** Big numbers without the extra font padding above and below the digits. */
private val TightNumber = TextStyle(
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.Both),
)

@Composable
private fun ScoreHeader(displayed: Int?) {
    Row {
        Text(
            text = displayed?.toString() ?: "?",
            modifier = Modifier.alignByBaseline(),
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
            style = TightNumber.copy(fontSize = 78.sp, lineHeight = 58.sp),
        )
        Text(
            "/10",
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = TightNumber.copy(fontSize = 32.sp, lineHeight = 28.sp),
            modifier = Modifier.alignByBaseline().padding(start = 6.dp),
        )
    }
}

/** White card with a coloured bar on the left, a coloured label and one line of text. */
@Composable
private fun AccentCard(title: String, body: String, accent: Color) {
    NotebookCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(14.dp).height(IntrinsicSize.Min)) {
            Box(
                Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
            Column(Modifier.padding(start = 13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accent)
                Text(body, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun CompareCard(title: String, result: InterviewResult?, accent: Color, modifier: Modifier = Modifier) {
    NotebookCard(modifier = modifier, borderColor = accent, borderWidth = 2.dp) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accent)
            Text(
                text = result?.scorecard?.score?.let { "$it/10" } ?: "–",
                fontWeight = FontWeight.ExtraBold,
                style = TightNumber.copy(fontSize = 30.sp, lineHeight = 40.sp),
            )
            Text(
                text = result?.let { String.format(Locale.US, "%,d tokens", it.usage.input) } ?: "–",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
