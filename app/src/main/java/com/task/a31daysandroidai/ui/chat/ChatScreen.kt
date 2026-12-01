package com.task.a31daysandroidai.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.ui.theme._31DaysAndroidAITheme

@Composable
fun ChatScreen(
    modifier: Modifier = Modifier,
    viewModel: ChatViewModel = viewModel(factory = ChatViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ChatContent(uiState = uiState, onSend = viewModel::send, modifier = modifier)
}

@Composable
private fun ChatContent(
    uiState: ChatUiState,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var prompt by rememberSaveable { mutableStateOf("") }
    val isLoading = uiState is ChatUiState.Loading

    Column(
        modifier = modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it },
            label = { Text("Prompt") },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onSend(prompt) },
            enabled = prompt.isNotBlank() && !isLoading,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text("Send")
        }

        when (uiState) {
            ChatUiState.Idle -> Unit
            ChatUiState.Loading -> Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator()
                Text("Thinking…")
            }
            is ChatUiState.Success -> {
                Text(
                    text = "${uiState.promptTokens} prompt tokens",
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(uiState.reply)
            }
            is ChatUiState.Error -> Text(
                text = "Error: ${uiState.message}",
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ChatContentPreview() {
    _31DaysAndroidAITheme {
        ChatContent(
            uiState = ChatUiState.Success("A token is a small chunk of text.", 9),
            onSend = {},
        )
    }
}
