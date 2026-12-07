package com.task.a31daysandroidai.ui.quiz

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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.task.a31daysandroidai.ui.share.quizShareText
import com.task.a31daysandroidai.ui.share.shareText

/** Entry point: reads the ViewModel and switches between the three stateless screens. */
@Composable
fun QuizScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: QuizViewModel = viewModel(factory = QuizViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val onEvent = viewModel::onEvent
    val context = LocalContext.current

    QuizTheme {
        Box(
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding),
        ) {
            QuizContent(
                state = state,
                onEvent = onEvent,
                onShare = {
                    shareText(context, quizShareText(state.wonPrize, state.topic), chooserTitle = "Share your score")
                },
            )
        }
    }
}

/** Stateless: everything comes in through [state], everything goes out through [onEvent]. */
@Composable
fun QuizContent(state: QuizUiState, onEvent: (QuizEvent) -> Unit, onShare: () -> Unit) {
    when (state.step) {
        QuizStep.Topic -> TopicScreen(
            selectedTopic = state.selectedTopic,
            customTopic = state.customTopic,
            isLoading = state.isLoading,
            canStart = state.canStart,
            error = state.error,
            onTopicSelected = { onEvent(QuizEvent.TopicSelected(it)) },
            onCustomTopicChange = { onEvent(QuizEvent.CustomTopicChanged(it)) },
            onStart = { onEvent(QuizEvent.StartClicked) },
            onRetry = { onEvent(QuizEvent.RetryClicked) },
        )
        QuizStep.Question -> state.current?.let { question ->
            QuestionScreen(
                question = question,
                questionNumber = state.questionNumber,
                prize = state.prize,
                selected = state.selected,
                hidden = state.hidden,
                canUseFiftyFifty = state.canUseFiftyFifty,
                canAskAi = state.canAskAi,
                isHintLoading = state.isHintLoading,
                hint = state.hint,
                reported = state.reported,
                message = state.message,
                hintError = state.hintError,
                onOptionClick = { onEvent(QuizEvent.OptionClicked(it)) },
                onFiftyFifty = { onEvent(QuizEvent.FiftyFiftyClicked) },
                onAskAi = { onEvent(QuizEvent.AskAiClicked) },
                onReport = { onEvent(QuizEvent.ReportClicked) },
            )
        }
        QuizStep.Result -> ResultScreen(
            wonPrize = state.wonPrize,
            topic = state.topic,
            missed = state.missed,
            onShare = onShare,
            onPlayAgain = { onEvent(QuizEvent.PlayAgainClicked) },
        )
    }
}
