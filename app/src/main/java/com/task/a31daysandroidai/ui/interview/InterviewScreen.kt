package com.task.a31daysandroidai.ui.interview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Entry point: reads the ViewModel and switches between the three stateless screens. */
@Composable
fun InterviewScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: InterviewViewModel = viewModel(factory = InterviewViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent

    InterviewTheme {
        Box(
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding),
        ) {
            when (state.step) {
                InterviewStep.Setup -> SetupScreen(
                    topic = state.topic,
                    level = state.level,
                    onTopicSelected = { onEvent(InterviewEvent.TopicSelected(it)) },
                    onLevelSelected = { onEvent(InterviewEvent.LevelSelected(it)) },
                    onStart = { onEvent(InterviewEvent.StartClicked) },
                )
                InterviewStep.Chat -> InterviewChatScreen(
                    state = state,
                    onDraftChange = { onEvent(InterviewEvent.DraftChanged(it)) },
                    onSend = { onEvent(InterviewEvent.SendClicked) },
                    onRetry = { onEvent(InterviewEvent.RetryClicked) },
                )
                InterviewStep.Scorecard -> ScorecardScreen(
                    topic = state.topic,
                    level = state.level,
                    full = state.full,
                    lastThree = state.lastThree,
                    onNewInterview = { onEvent(InterviewEvent.NewInterviewClicked) },
                )
            }
        }
    }
}
