package com.task.a31daysandroidai.ui.interview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import com.task.a31daysandroidai.data.interview.TOTAL_QUESTIONS
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.task.a31daysandroidai.R
import com.task.a31daysandroidai.data.interview.Usage
import java.util.Locale

private val MeterHeight = 27.dp

@Composable
fun InterviewChatScreen(
    state: InterviewUiState,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    // Scroll to the very bottom whenever a message lands, the dots appear or an error shows.
    // Keyed on each piece separately: when a reply arrives the dots leave as the message
    // comes in, so the total item count alone would not change.
    LaunchedEffect(state.messages.size, state.isWaiting, state.error) {
        listState.scrollToBottom()
    }

    // imePadding keeps the answer box and Send above the keyboard.
    Column(modifier.fillMaxSize().imePadding()) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            Text(
                "Question ${state.questionNumber} of $TOTAL_QUESTIONS",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
            StepProgress(
                current = state.questionNumber,
                total = TOTAL_QUESTIONS,
                modifier = Modifier.padding(top = 10.dp),
            )
            TokenMeter(
                usage = state.usage,
                requestInputTokens = state.requestInputTokens,
                modifier = Modifier.padding(top = 16.dp),
            )
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val bubbleMax = maxWidth * 0.85f
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.messages) { message -> MessageBubble(message, maxWidth = bubbleMax) }
                if (state.isWaiting) item { TypingDots() }
                state.error?.let { error -> item { ErrorRow(error, onRetry) } }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            OutlinedTextField(
                value = state.draft,
                onValueChange = onDraftChange,
                modifier = Modifier.weight(1f).heightIn(min = 74.dp),
                placeholder = {
                    Text("Type your answer…", color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                },
                textStyle = MaterialTheme.typography.bodyMedium,
                shape = CardShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                maxLines = 6,
            )
            FilledIconButton(
                onClick = onSend,
                enabled = state.canSend,
                modifier = Modifier.size(52.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Icon(painterResource(R.drawable.ic_arrow_up), contentDescription = "Send")
            }
        }
    }
}

/** Scrolls to the end of the last item, not just its top, so long replies are fully visible. */
private suspend fun LazyListState.scrollToBottom() {
    val lastIndex = layoutInfo.totalItemsCount - 1
    if (lastIndex < 0) return
    animateScrollToItem(lastIndex)
    val info = layoutInfo
    val last = info.visibleItemsInfo.lastOrNull() ?: return
    val overflow = last.offset + last.size + info.afterContentPadding - info.viewportEndOffset
    if (overflow > 0) animateScrollBy(overflow.toFloat())
}

@Composable
private fun StepProgress(current: Int, total: Int, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        repeat(total) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(7.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (index < current) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
            )
        }
    }
}

/** "1,240 tokens · $0.0009" plus one bar per request, sized by its input tokens. */
@Composable
private fun TokenMeter(usage: Usage, requestInputTokens: List<Int>, modifier: Modifier = Modifier) {
    NotebookCard(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = String.format(Locale.US, "%,d tokens · $%.4f", usage.total, usage.usd),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
            )
            val max = requestInputTokens.maxOrNull()?.coerceAtLeast(1) ?: 1
            Row(
                modifier = Modifier.height(MeterHeight),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                requestInputTokens.forEachIndexed { index, tokens ->
                    // Each new bar grows up from zero; later bars sit to the right.
                    val fraction = remember(index) { Animatable(0f) }
                    LaunchedEffect(tokens, max) { fraction.animateTo(tokens.toFloat() / max, tween(500)) }
                    Box(
                        Modifier
                            .width(11.dp)
                            .height(MeterHeight * fraction.value.coerceIn(0.1f, 1f))
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.secondary),
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, maxWidth: Dp) {
    val fromInterviewer = message.fromInterviewer
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (fromInterviewer) Arrangement.Start else Arrangement.End,
    ) {
        if (fromInterviewer) {
            NotebookCard(modifier = Modifier.widthIn(max = maxWidth)) { BubbleText(message.text) }
        } else {
            NotebookCard(
                modifier = Modifier.widthIn(max = maxWidth),
                borderColor = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) { BubbleText(message.text) }
        }
    }
}

@Composable
private fun BubbleText(text: String) {
    Text(
        text,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

/** Three dots that pulse one after another while the interviewer is "typing". */
@Composable
private fun TypingDots() {
    val transition = rememberInfiniteTransition(label = "dots")
    Row(
        modifier = Modifier.padding(start = 9.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(3) { index ->
            val alpha by transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 0.9f,
                animationSpec = infiniteRepeatable(
                    animation = tween(500),
                    repeatMode = RepeatMode.Reverse,
                    initialStartOffset = StartOffset(index * 170),
                ),
                label = "dot$index",
            )
            Box(
                Modifier
                    .size(10.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant),
            )
        }
    }
}

@Composable
private fun ErrorRow(error: String, onRetry: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Something went wrong: $error", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(
            onClick = onRetry,
            shape = CardShape,
            modifier = Modifier.heightIn(min = 48.dp),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
        ) {
            Text("Retry", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
        }
    }
}
