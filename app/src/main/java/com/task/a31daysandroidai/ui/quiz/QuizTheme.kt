package com.task.a31daysandroidai.ui.quiz

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// TV quiz show palette.
private val Navy = Color(0xFF0B1D3A)
private val NavyCard = Color(0xFF13294B)
private val Gold = Color(0xFFF2C14E)
private val Correct = Color(0xFF2E9E62)
private val Wrong = Color(0xFFD9534F)

val QuizCardShape = RoundedCornerShape(16.dp)

/** Colours Material has no slot for. */
@Immutable
data class QuizColors(
    /** Prize text: gold on dark, a deeper gold on light so it stays readable. */
    val prize: Color,
    val correct: Color,
    val wrong: Color,
    val onAnswer: Color = Color.White,
)

private val DarkQuizColors = QuizColors(prize = Gold, correct = Correct, wrong = Wrong)
private val LightQuizColors = QuizColors(prize = Color(0xFF9A6B00), correct = Correct, wrong = Wrong)

private val LocalQuizColors = staticCompositionLocalOf { DarkQuizColors }

object QuizTheme {
    val colors: QuizColors
        @Composable @ReadOnlyComposable get() = LocalQuizColors.current
}

private val ShowDark = darkColorScheme(
    primary = Gold, // gold buttons, selected chip, ladder
    onPrimary = Navy,
    background = Navy,
    onBackground = Color.White,
    surface = Navy,
    onSurface = Color.White,
    surfaceContainer = NavyCard, // cards and option buttons
    onSurfaceVariant = Color(0xFFB4C0D6), // muted text
    outline = Color(0xFF26426E), // card borders
    outlineVariant = Color(0xFF26426E), // empty ladder steps
    error = Wrong,
)

private val ShowLight = lightColorScheme(
    primary = Gold,
    onPrimary = Navy,
    background = Color(0xFFF3F5FA),
    onBackground = Navy,
    surface = Color(0xFFF3F5FA),
    onSurface = Navy,
    surfaceContainer = Color.White,
    onSurfaceVariant = Color(0xFF4D5B74),
    outline = Color(0xFFC9D2E3),
    outlineVariant = Color(0xFFD8DEEA),
    error = Color(0xFFB83B37),
)

/** Dark TV studio by default, with a light version. Body text is 16sp or more. */
@Composable
fun QuizTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val base = Typography()
    val typography = base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
        bodyLarge = base.bodyLarge.copy(fontSize = 17.sp, lineHeight = 25.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 23.sp),
        labelLarge = base.labelLarge.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
    )
    CompositionLocalProvider(LocalQuizColors provides if (darkTheme) DarkQuizColors else LightQuizColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) ShowDark else ShowLight,
            typography = typography,
            content = content,
        )
    }
}
