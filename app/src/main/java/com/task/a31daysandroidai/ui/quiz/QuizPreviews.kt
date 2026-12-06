package com.task.a31daysandroidai.ui.quiz

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.task.a31daysandroidai.data.quiz.Question

// Sample data for the previews only; the running app gets its questions from QuizViewModel.

private val previewQuestion = Question(
    question = "Who captained India to the 2011 Cricket World Cup title?",
    options = listOf("Sourav Ganguly", "MS Dhoni", "Rahul Dravid", "Virat Kohli"),
    answer = 1,
    explanation = "Dhoni led India and hit the winning six in the final.",
    level = "easy",
)

private val previewMissed = Question(
    question = "Which ground hosted India's first Test match in 1932?",
    options = listOf("Eden Gardens", "Lord's, London", "Wankhede", "The Oval"),
    answer = 1,
    explanation = "India played its first Test against England at Lord's.",
    level = "hard",
)

@Composable
private fun PreviewFrame(content: @Composable () -> Unit) {
    QuizTheme {
        Box(Modifier.background(MaterialTheme.colorScheme.background)) { content() }
    }
}

@Preview(name = "Topic · light", showBackground = true, heightDp = 720)
@Preview(name = "Topic · dark", showBackground = true, heightDp = 720, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TopicPreview() = PreviewFrame {
    TopicScreen(
        selectedTopic = "Cricket",
        customTopic = "",
        isLoading = false,
        canStart = true,
        error = null,
        onTopicSelected = {},
        onCustomTopicChange = {},
        onStart = {},
        onRetry = {},
    )
}

@Preview(name = "Topic loading · light", showBackground = true, heightDp = 720)
@Preview(name = "Topic loading · dark", showBackground = true, heightDp = 720, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun TopicLoadingPreview() = PreviewFrame {
    TopicScreen(
        selectedTopic = null,
        customTopic = "Formula 1",
        isLoading = true,
        canStart = false,
        error = null,
        onTopicSelected = {},
        onCustomTopicChange = {},
        onStart = {},
        onRetry = {},
    )
}

@Preview(name = "Question · light", showBackground = true, heightDp = 800)
@Preview(name = "Question · dark", showBackground = true, heightDp = 800, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QuestionPreview() = PreviewFrame {
    QuestionScreen(
        question = previewQuestion,
        questionNumber = 7,
        prize = "€10,000",
        selected = 1,
        hidden = emptySet(),
        canUseFiftyFifty = false,
        canAskAi = false,
        isHintLoading = false,
        hint = null,
        reported = false,
        message = null,
        onOptionClick = {},
        onFiftyFifty = {},
        onAskAi = {},
        onReport = {},
    )
}

@Preview(name = "Question lifelines · light", showBackground = true, heightDp = 860)
@Preview(name = "Question lifelines · dark", showBackground = true, heightDp = 860, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun QuestionLifelinesPreview() = PreviewFrame {
    QuestionScreen(
        question = previewQuestion,
        questionNumber = 3,
        prize = "€500",
        selected = null,
        hidden = setOf(2, 3),
        canUseFiftyFifty = false,
        canAskAi = false,
        isHintLoading = false,
        hint = "Think of the captain known for finishing games calmly.",
        reported = true,
        message = REPORT_THANKS,
        onOptionClick = {},
        onFiftyFifty = {},
        onAskAi = {},
        onReport = {},
    )
}

@Preview(name = "Result · light", showBackground = true, heightDp = 720)
@Preview(name = "Result · dark", showBackground = true, heightDp = 720, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ResultPreview() = PreviewFrame {
    ResultScreen(wonPrize = "€25,000", topic = "Cricket", missed = previewMissed, onShare = {}, onPlayAgain = {})
}
