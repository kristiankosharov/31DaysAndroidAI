package com.task.a31daysandroidai.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.R
import com.task.a31daysandroidai.ui.common.ErrorCard
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.DurationUnit

/** What the button at the end of the input field does right now. */
enum class ComposerButtonState { Disabled, Send, Stop }

@Composable
fun ChatScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: ChatViewModel = viewModel(factory = ChatViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ChatContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

@Composable
private fun ChatContent(
    uiState: ChatUiState,
    onEvent: (ChatEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var prompt by rememberSaveable { mutableStateOf("") }
    val buttonState = when {
        uiState.isStreaming -> ComposerButtonState.Stop
        prompt.isNotBlank() -> ComposerButtonState.Send
        else -> ComposerButtonState.Disabled
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
            .imePadding(),
    ) {
        MessageList(messages = uiState.messages, modifier = Modifier.weight(1f))
        uiState.error?.let {
            ErrorCard(
                message = it,
                onRetry = { onEvent(ChatEvent.RetryClicked) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        Composer(
            prompt = prompt,
            onPromptChange = { prompt = it },
            buttonState = buttonState,
            onSend = {
                onEvent(ChatEvent.SendClicked(prompt))
                prompt = ""
            },
            onStop = { onEvent(ChatEvent.StopClicked) },
        )
    }
}

@Composable
private fun MessageList(messages: List<ChatMessage>, modifier: Modifier = Modifier) {
    if (messages.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Ask Gemini anything",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    // Reversed so the newest message sits at the bottom and a streaming reply grows upward
    // while staying in view.
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) { listState.animateScrollToItem(0) }

    LazyColumn(
        state = listState,
        reverseLayout = true,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(messages.asReversed(), key = { it.id }) { message ->
            when (message) {
                is ChatMessage.User -> UserBubble(message)
                is ChatMessage.Model -> ModelBubble(message)
            }
        }
    }
}

@Composable
private fun UserBubble(message: ChatMessage.User) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Text(message.text, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
        }
        message.promptTokens?.let {
            MetaText("$it prompt tokens", modifier = Modifier.padding(top = 4.dp, end = 4.dp))
        }
    }
}

@Composable
private fun ModelBubble(message: ChatMessage.Model) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (message.text.isEmpty() && message.isStreaming) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Thinking…")
                    }
                } else if (message.text.isNotEmpty()) {
                    Text(message.text)
                } else {
                    MetaText(
                        when {
                            message.cancelled -> "Stopped"
                            message.failed -> "Failed"
                            else -> "No reply"
                        },
                    )
                }
            }
        }
        if (message.timeToFirstToken != null || message.totalTime != null) {
            MetaText(timingLabel(message), modifier = Modifier.padding(top = 4.dp, start = 4.dp))
        }
    }
}

@Composable
private fun MetaText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun Composer(
    prompt: String,
    onPromptChange: (String) -> Unit,
    buttonState: ComposerButtonState,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    OutlinedTextField(
        value = prompt,
        onValueChange = onPromptChange,
        placeholder = { Text("Message") },
        maxLines = 5,
        shape = RoundedCornerShape(28.dp),
        trailingIcon = {
            ComposerButton(state = buttonState, onSend = onSend, onStop = onStop)
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun ComposerButton(
    state: ComposerButtonState,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val isStop = state == ComposerButtonState.Stop
    FilledIconButton(
        onClick = if (isStop) onStop else onSend,
        enabled = state != ComposerButtonState.Disabled,
        colors = if (isStop) {
            IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            )
        } else {
            IconButtonDefaults.filledIconButtonColors()
        },
        modifier = Modifier.padding(end = 4.dp),
    ) {
        Icon(
            painter = painterResource(if (isStop) R.drawable.ic_stop else R.drawable.ic_send),
            contentDescription = if (isStop) "Stop" else "Send",
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun timingLabel(message: ChatMessage.Model): String {
    val ttft = message.timeToFirstToken?.let { "${it.inWholeMilliseconds} ms" } ?: "–"
    val total = message.totalTime?.let(::formatSeconds) ?: "…"
    val suffix = if (message.cancelled) " (stopped)" else ""
    return "TTFT: $ttft · Total: $total$suffix"
}

private fun formatSeconds(duration: Duration): String =
    String.format(Locale.US, "%.2f s", duration.toDouble(DurationUnit.SECONDS))

@Preview(showBackground = true)
@Composable
private fun ChatContentPreview() {
    _31DaysAndroidAITheme {
        ChatContent(
            uiState = ChatUiState(
                messages = listOf(
                    ChatMessage.User(id = 0, text = "What is a token?", promptTokens = 9),
                    ChatMessage.Model(
                        id = 1,
                        text = "A token is a small chunk of text.",
                        timeToFirstToken = 420.milliseconds,
                        totalTime = 1830.milliseconds,
                        isStreaming = false,
                    ),
                    ChatMessage.User(id = 2, text = "Give me an example."),
                    ChatMessage.Model(id = 3, text = "\"Hello\" is usually one"),
                ),
            ),
            onEvent = {},
        )
    }
}
