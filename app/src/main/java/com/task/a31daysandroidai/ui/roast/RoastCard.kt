package com.task.a31daysandroidai.ui.roast

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.task.a31daysandroidai.data.models.Roast

// Fixed colours: the card is always dark, whatever the app theme, so shared images look the same.
private val CardBackground = Color(0xFF16181D)
private val CodeBackground = Color(0xFF0D0E11)
private val TextPrimary = Color(0xFFF2F2F5)
private val TextMuted = Color(0xFF8B8F99)
private val ScoreRed = Color(0xFFFF5252)
private val ScoreAmber = Color(0xFFFFB300)
private val ScoreGreen = Color(0xFF4CD964)

fun scoreColor(score: Int): Color = when {
    score <= 4 -> ScoreRed
    score <= 7 -> ScoreAmber
    else -> ScoreGreen
}

/** The shareable card. [displayedScore] is the counting-up value, not necessarily the final score. */
@Composable
fun RoastCard(
    code: String,
    roast: Roast,
    displayedScore: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardBackground)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CodeBlock(text = code, maxLines = 6, color = TextMuted)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = roast.roast,
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                color = TextPrimary,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = displayedScore.toString(),
                    color = scoreColor(displayedScore),
                    fontSize = 72.sp,
                    lineHeight = 72.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(text = "/ 10", color = TextMuted, fontSize = 14.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("FIX", color = ScoreGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            CodeBlock(text = roast.fix, color = TextPrimary)
        }

        HorizontalDivider(color = TextMuted.copy(alpha = 0.25f))
        Text(
            text = "Roasted by my own AI app · #31DaysOfAndroidAI",
            color = TextMuted,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun CodeBlock(text: String, color: Color, maxLines: Int = Int.MAX_VALUE) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CodeBackground)
            .padding(12.dp),
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Preview
@Composable
private fun RoastCardPreview() {
    RoastCard(
        code = "fun loadUsers() {\n    Thread.sleep(5000) // wait for the API\n    textView.text = users!!.toString()\n}",
        roast = Roast(
            roast = "Blocking the main thread for five seconds. Bold strategy for an ANR speedrun.",
            fix = "viewModelScope.launch {\n    val users = repository.loadUsers()\n    _state.value = users\n}",
            score = 2,
        ),
        displayedScore = 2,
    )
}
