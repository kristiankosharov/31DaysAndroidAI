package com.task.a31daysandroidai.ui.interview

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.task.a31daysandroidai.data.interview.InterviewResult
import com.task.a31daysandroidai.data.interview.Scorecard
import com.task.a31daysandroidai.data.interview.Usage

// Sample states for the previews only; the running app gets its data from InterviewViewModel.

private val chatPreviewState = InterviewUiState(
    step = InterviewStep.Chat,
    topic = "Compose",
    level = "Mid",
    answered = 2,
    messages = listOf(
        ChatMessage("How do you keep state when the screen rotates?", fromInterviewer = true),
        ChatMessage("I'd use rememberSaveable for UI state, and a ViewModel for the rest.", fromInterviewer = false),
        ChatMessage("You said a ViewModel. What happens to it if the system kills your app?", fromInterviewer = true),
        ChatMessage("It's lost, so I'd save the ID in SavedStateHandle.", fromInterviewer = false),
    ),
    draft = "",
    isWaiting = true,
    usage = Usage(input = 1_180, output = 60),
    requestInputTokens = listOf(180, 390, 610),
)

private val scorecardPreviewFull = InterviewResult(
    reply = "",
    scorecard = Scorecard(
        score = 7,
        strongest = "Answer 1: clear on state",
        weakest = "Answer 4: vague on keys",
        studyNext = "Side effects in Compose",
    ),
    usage = Usage(input = 1_200, output = 70),
)

private val scorecardPreviewShort = scorecardPreviewFull.copy(
    scorecard = scorecardPreviewFull.scorecard?.copy(score = 6),
    usage = Usage(input = 800, output = 66),
)

@Composable
private fun PreviewFrame(content: @Composable () -> Unit) {
    InterviewTheme {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) { content() }
    }
}

@Preview(name = "Setup · light", showBackground = true)
@Preview(name = "Setup · dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SetupPreview() = PreviewFrame {
    SetupScreen(topic = "Coroutines", level = "Senior", onTopicSelected = {}, onLevelSelected = {}, onStart = {})
}

@Preview(name = "Interview · light", showBackground = true, heightDp = 760)
@Preview(name = "Interview · dark", showBackground = true, heightDp = 760, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun InterviewChatPreview() = PreviewFrame {
    InterviewChatScreen(state = chatPreviewState, onDraftChange = {}, onSend = {}, onRetry = {})
}

@Preview(name = "Scorecard · light", showBackground = true, heightDp = 900)
@Preview(name = "Scorecard · dark", showBackground = true, heightDp = 900, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ScorecardPreview() = PreviewFrame {
    ScorecardScreen(topic = "Compose", level = "Senior", full = scorecardPreviewFull, lastThree = scorecardPreviewShort, onNewInterview = {})
}
