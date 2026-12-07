package com.task.a31daysandroidai.ui.quiz

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.task.a31daysandroidai.data.quiz.QUESTIONS_PER_GAME
import com.task.a31daysandroidai.data.quiz.Question
import com.task.a31daysandroidai.ui.common.ErrorCard

private val LETTERS = listOf("A", "B", "C", "D")

@Composable
fun QuestionScreen(
    question: Question,
    questionNumber: Int,
    prize: String,
    selected: Int?,
    hidden: Set<Int>,
    canUseFiftyFifty: Boolean,
    canAskAi: Boolean,
    isHintLoading: Boolean,
    hint: String?,
    reported: Boolean,
    message: String?,
    onOptionClick: (Int) -> Unit,
    onFiftyFifty: () -> Unit,
    onAskAi: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
    hintError: String? = null,
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PrizeHeader(questionNumber, prize)
        PrizeLadder(current = questionNumber - 1)

        Card(
            shape = QuizCardShape,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
            Text(
                question.question,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(20.dp).heightIn(min = 72.dp),
            )
        }

        question.options.forEachIndexed { i, option ->
            OptionButton(
                letter = LETTERS.getOrElse(i) { "${i + 1}" },
                text = option,
                result = when {
                    selected == null -> OptionResult.None
                    i == question.answer -> OptionResult.Correct
                    i == selected -> OptionResult.Wrong
                    else -> OptionResult.None
                },
                isHidden = i in hidden,
                enabled = selected == null && i !in hidden,
                onClick = { onOptionClick(i) },
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
            LifelineButton("50:50", enabled = canUseFiftyFifty, onClick = onFiftyFifty, modifier = Modifier.weight(1f))
            LifelineButton("Ask the AI", enabled = canAskAi, onClick = onAskAi, modifier = Modifier.weight(1f))
        }

        if (isHintLoading || hint != null) HintCard(hint, isHintLoading)
        hintError?.let { ErrorCard(message = it, onRetry = onAskAi, retryEnabled = canAskAi) }

        TextButton(
            onClick = onReport,
            enabled = !reported,
            modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp),
        ) {
            Text(
                if (reported) "Reported" else "Report a wrong answer",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (message != null) {
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun PrizeHeader(questionNumber: Int, prize: String) {
    Column {
        Text(
            "Question $questionNumber for",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            prize,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = QuizTheme.colors.prize,
        )
    }
}

/** Ten slim steps: gold for the ones climbed, bright for the current one. */
@Composable
fun PrizeLadder(current: Int, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Step ${current + 1} of $QUESTIONS_PER_GAME" },
    ) {
        repeat(QUESTIONS_PER_GAME) { i ->
            val color = when {
                i < current -> MaterialTheme.colorScheme.primary
                i == current -> MaterialTheme.colorScheme.onBackground
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(6.dp)
                    .background(color, CircleShape),
            )
        }
    }
}

private enum class OptionResult { None, Correct, Wrong }

@Composable
private fun OptionButton(
    letter: String,
    text: String,
    result: OptionResult,
    isHidden: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = QuizTheme.colors
    val container = when (result) {
        OptionResult.Correct -> colors.correct
        OptionResult.Wrong -> colors.wrong
        OptionResult.None -> MaterialTheme.colorScheme.surfaceContainer
    }
    val content = if (result == OptionResult.None) MaterialTheme.colorScheme.onSurface else colors.onAnswer
    val letterColor = if (result == OptionResult.None) colors.prize else colors.onAnswer
    val border = if (result == OptionResult.None) MaterialTheme.colorScheme.outline else Color.Transparent

    Card(
        onClick = onClick,
        enabled = enabled,
        shape = QuizCardShape,
        colors = CardDefaults.cardColors(
            containerColor = container,
            contentColor = content,
            // Keep the reveal colours when the buttons lock.
            disabledContainerColor = if (isHidden) container.copy(alpha = 0.4f) else container,
            disabledContentColor = content,
        ),
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics {
                contentDescription = when {
                    isHidden -> "Option $letter removed"
                    result == OptionResult.Correct -> "Option $letter, $text, correct"
                    result == OptionResult.Wrong -> "Option $letter, $text, wrong"
                    else -> "Option $letter, $text"
                }
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(letter, fontWeight = FontWeight.ExtraBold, color = letterColor, modifier = Modifier.width(28.dp))
            // 50:50 leaves the slot so the other options don't jump.
            Text(
                if (isHidden) "" else text,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun LifelineButton(label: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = QuizCardShape,
        border = BorderStroke(
            1.5.dp,
            if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = modifier.heightIn(min = 52.dp),
    ) {
        Text(
            label,
            color = if (enabled) QuizTheme.colors.prize else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun HintCard(hint: String?, isLoading: Boolean) {
    Card(
        shape = QuizCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
            if (isLoading) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Text("The AI is thinking…", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 12.dp))
            } else {
                Text(
                    "AI hint: ${hint.orEmpty()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
