package com.task.a31daysandroidai.ui.interview

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Notebook palette.
private val Paper = Color(0xFFFBF7EE)
private val Ink = Color(0xFF073042)
private val Green = Color(0xFF157447)
private val Blue = Color(0xFF2747D4)
private val Rust = Color(0xFFB3541E)

private val NotebookLight = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6EEDF),
    onPrimaryContainer = Ink,
    secondary = Blue,
    onSecondary = Color.White,
    tertiary = Blue,
    onTertiary = Color.White,
    error = Rust,
    onError = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF1EBDD),
    onSurfaceVariant = Color(0xFF536660), // muted text
    surfaceContainerLowest = Color.White, // cards and bubbles
    surfaceContainer = Color(0xFFF4EFE3),
    outline = Color(0xFFC5CDC9), // thin card borders
    outlineVariant = Color(0xFFD5DBD7), // empty progress steps
)

private val NotebookDark = darkColorScheme(
    primary = Color(0xFF6FCB98),
    onPrimary = Color(0xFF00391F),
    primaryContainer = Color(0xFF14523A),
    onPrimaryContainer = Color(0xFFD6EEDF),
    secondary = Color(0xFFA3B4FF),
    onSecondary = Color(0xFF0A1A6B),
    tertiary = Color(0xFFA3B4FF),
    onTertiary = Color(0xFF0A1A6B),
    error = Color(0xFFF0A070),
    onError = Color(0xFF4A1E05),
    background = Color(0xFF0E191E),
    onBackground = Color(0xFFE8EEEA),
    surface = Color(0xFF0E191E),
    onSurface = Color(0xFFE8EEEA),
    surfaceVariant = Color(0xFF1A272D),
    onSurfaceVariant = Color(0xFFA8B9BF),
    surfaceContainerLowest = Color(0xFF16242A),
    surfaceContainer = Color(0xFF152228),
    outline = Color(0xFF34474F),
    outlineVariant = Color(0xFF2A3C43),
)

/** Calm notebook look for the Mock Interviewer: large titles, body text at 16sp or more. */
@Composable
fun InterviewTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val base = Typography()
    val typography = base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontSize = 17.sp, lineHeight = 25.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 16.sp, lineHeight = 23.sp),
        labelLarge = base.labelLarge.copy(fontSize = 16.sp),
    )
    MaterialTheme(
        colorScheme = if (darkTheme) NotebookDark else NotebookLight,
        typography = typography,
        content = content,
    )
}
