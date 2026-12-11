package com.task.a31daysandroidai.ui.localchat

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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.data.models.LoadedModel
import com.task.a31daysandroidai.data.models.ReplyStats
import com.task.a31daysandroidai.ui.common.ErrorCard
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme
import kotlin.math.roundToInt

@Composable
fun LocalChatScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: LocalChatViewModel = viewModel(factory = LocalChatViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LocalChatContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        contentPadding = contentPadding,
        modifier = modifier,
    )
}

/** The "New chat" action for the top bar. It shares the screen's ViewModel (same owner, same factory). */
@Composable
fun LocalChatActions(viewModel: LocalChatViewModel = viewModel(factory = LocalChatViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    TextButton(
        onClick = { viewModel.onEvent(LocalChatEvent.NewChatClicked) },
        enabled = uiState.model is ModelStatus.Loaded && uiState.messages.isNotEmpty(),
    ) {
        Text("New chat")
    }
}

@Composable
private fun LocalChatContent(
    uiState: LocalChatUiState,
    onEvent: (LocalChatEvent) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    var text by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .consumeWindowInsets(contentPadding)
            .imePadding(),
    ) {
        ModelCard(
            status = uiState.model,
            onLoad = { onEvent(LocalChatEvent.LoadClicked) },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        MessageList(
            messages = uiState.messages,
            loaded = uiState.model is ModelStatus.Loaded,
            modifier = Modifier.weight(1f),
        )
        uiState.contextFull?.let {
            ContextFullCard(
                full = it,
                onEvent = onEvent,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        if (uiState.compacting) {
            CompactingCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
        }
        uiState.error?.let {
            ErrorCard(
                message = it,
                onRetry = { onEvent(LocalChatEvent.RetryClicked) },
                retryEnabled = uiState.canSend,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        Composer(
            text = text,
            onTextChange = { text = it },
            enabled = uiState.canSend,
            isStreaming = uiState.isStreaming,
            onSend = {
                onEvent(LocalChatEvent.SendClicked(text))
                text = ""
            },
            onStop = { onEvent(LocalChatEvent.StopClicked) },
        )
    }
}

@Composable
private fun ModelCard(status: ModelStatus, onLoad: () -> Unit, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (status) {
                ModelStatus.NotLoaded -> TitleWithButton("Model not loaded", "Load", onLoad)
                ModelStatus.Loading -> {
                    Text("Loading… (this can take 10 seconds)", style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                is ModelStatus.Loaded -> Text(
                    text = loadedLabel(status.model),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                is ModelStatus.Missing -> {
                    TitleWithButton("No model on this phone yet", "Load", onLoad)
                    Text(
                        "Run the app once, then copy the model over USB from your laptop:",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SelectionContainer {
                            Text(
                                text = status.adbCommand,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
                is ModelStatus.Failed -> {
                    TitleWithButton("Model not loaded", "Try again", onLoad)
                    Text(
                        status.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleWithButton(title: String, button: String, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Button(onClick = onClick) { Text(button) }
    }
}

@Composable
private fun MessageList(messages: List<LocalMessage>, loaded: Boolean, modifier: Modifier = Modifier) {
    if (messages.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (loaded) "Ask anything. Try it in airplane mode." else "Load the model to start",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    // Reversed, so the newest message sits at the bottom and a streaming reply stays in view.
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
                is LocalMessage.User -> UserBubble(message)
                is LocalMessage.Model -> ModelBubble(message)
                is LocalMessage.Summary -> SummaryBubble(message)
            }
        }
    }
}

@Composable
private fun UserBubble(message: LocalMessage.User) {
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Text(message.text, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
        }
    }
}

@Composable
private fun ModelBubble(message: LocalMessage.Model) {
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                when {
                    message.text.isNotEmpty() -> Text(message.text)
                    message.isStreaming -> Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Thinking…")
                    }
                    else -> MetaText(if (message.cancelled) "Stopped" else if (message.failed) "Failed" else "No reply")
                }
            }
        }
        val meta = when {
            message.stats != null -> statsLabel(message.stats)
            message.cancelled && message.text.isNotEmpty() -> "Stopped"
            else -> null
        }
        meta?.let { MetaText(it, modifier = Modifier.padding(top = 4.dp, start = 4.dp)) }
    }
}

@Composable
private fun SummaryBubble(message: LocalMessage.Summary) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "Earlier messages, compacted",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

/** The message didn't fit in the context window: start over, or summarise and keep going. */
@Composable
private fun ContextFullCard(full: ContextFull, onEvent: (LocalChatEvent) -> Unit, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (full.messageTooLong) "This message is too long" else "This chat is full",
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = when {
                    full.messageTooLong ->
                        "Your message is ${"%,d".format(full.input)} tokens, and the model holds " +
                            "${"%,d".format(full.max)} including its reply. Shorten it and send again."
                    full.compactFailed ->
                        "Compacting didn't work. Start a new chat to send your message."
                    else ->
                        "${"%,d".format(full.used)} tokens in the chat + ${"%,d".format(full.input)} in your message " +
                            "is more than the ${"%,d".format(full.max)} the model can hold. " +
                            "Compact keeps a short summary and your last exchange."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                if (full.messageTooLong) {
                    Button(onClick = { onEvent(LocalChatEvent.DismissContextFullClicked) }) { Text("OK") }
                } else {
                    OutlinedButton(onClick = { onEvent(LocalChatEvent.StartFreshClicked) }) { Text("Start new chat") }
                    if (!full.compactFailed) {
                        Button(onClick = { onEvent(LocalChatEvent.CompactClicked) }) { Text("Compact chat") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactingCard(modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Compacting the chat…", style = MaterialTheme.typography.titleMedium)
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(
                "The model is summarising the earlier messages, then it answers yours.",
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Start,
            )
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
    text: String,
    onTextChange: (String) -> Unit,
    enabled: Boolean,
    isStreaming: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            enabled = enabled,
            placeholder = { Text("Message") },
            maxLines = 5,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier.weight(1f),
        )
        if (isStreaming) {
            Button(
                onClick = onStop,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) { Text("Stop") }
        } else {
            Button(onClick = onSend, enabled = enabled && text.isNotBlank()) { Text("Send") }
        }
    }
}

private fun loadedLabel(model: LoadedModel): String =
    "${model.name} · ${model.backend} · loaded in ${"%,d".format(model.loadMs)} ms"

private fun statsLabel(stats: ReplyStats): String =
    "First token ${"%,d".format(stats.firstTokenMs)} ms · ≈ ${stats.tokensPerSecond.roundToInt()} tokens/s"

@Preview(showBackground = true)
@Composable
private fun LocalChatLoadedPreview() {
    _31DaysAndroidAITheme {
        LocalChatContent(
            uiState = LocalChatUiState(
                model = ModelStatus.Loaded(LoadedModel("Gemma", "GPU", 3_420)),
                messages = listOf(
                    LocalMessage.User(0, "What is a ViewModel?"),
                    LocalMessage.Model(
                        id = 1,
                        text = "A ViewModel holds screen state and survives configuration changes.",
                        stats = ReplyStats(firstTokenMs = 640, tokensPerSecond = 24.2),
                        isStreaming = false,
                    ),
                    LocalMessage.User(2, "And a StateFlow?"),
                    LocalMessage.Model(3, text = "A StateFlow always has a"),
                ),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LocalChatFullPreview() {
    _31DaysAndroidAITheme {
        LocalChatContent(
            uiState = LocalChatUiState(
                model = ModelStatus.Loaded(LoadedModel("Gemma", "CPU", 2_653)),
                messages = listOf(
                    LocalMessage.Summary(0, "The user is building a Compose chat app with a ViewModel and StateFlow."),
                    LocalMessage.User(1, "Now explain Room in detail…"),
                ),
                contextFull = ContextFull(used = 2_752, input = 1_401, max = 4_096),
            ),
            onEvent = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LocalChatMissingPreview() {
    _31DaysAndroidAITheme {
        LocalChatContent(
            uiState = LocalChatUiState(
                model = ModelStatus.Missing(
                    "adb push gemma3-1b-it-int4.litertlm /storage/emulated/0/Android/data/com.task.a31daysandroidai/files/",
                ),
            ),
            onEvent = {},
        )
    }
}
