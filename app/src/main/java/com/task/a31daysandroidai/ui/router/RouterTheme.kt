package com.task.a31daysandroidai.ui.router

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// "Hybrid" palette: indigo for the cloud, teal for the phone, amber for private.
private val Indigo = Color(0xFF4F46E5)
private val IndigoLight = Color(0xFFA5B4FC)
private val Teal = Color(0xFF0F9F8F)
private val TealLight = Color(0xFF5EEAD4)
private val Amber = Color(0xFFB45309)
private val AmberLight = Color(0xFFFCD34D)

/** Chat bubbles: the tail corner points at whoever spoke. */
val UserBubbleShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 6.dp, bottomStart = 24.dp)
val ReplyBubbleShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp)
val PillShape = CircleShape

/** Colours Material has no slot for. */
@Immutable
data class RouterColors(
    /** Answers from this phone: the source pill, the "on this phone" status. */
    val device: Color,
    val onDeviceContainer: Color,
    val deviceContainer: Color,
    /** Answers from the cloud. */
    val cloud: Color,
    val cloudContainer: Color,
    val onCloudContainer: Color,
    /** The private switch and tag. */
    val private: Color,
    val privateContainer: Color,
    /** The user's bubble. */
    val userBubble: Brush,
    val onUserBubble: Color,
)

private val LightRouterColors = RouterColors(
    device = Teal,
    deviceContainer = Color(0xFFCCF5EF),
    onDeviceContainer = Color(0xFF00423B),
    cloud = Indigo,
    cloudContainer = Color(0xFFE0E7FF),
    onCloudContainer = Color(0xFF1E1B6B),
    private = Amber,
    privateContainer = Color(0xFFFEF3C7),
    userBubble = Brush.linearGradient(listOf(Indigo, Color(0xFF7C3AED))),
    onUserBubble = Color.White,
)

private val DarkRouterColors = RouterColors(
    device = TealLight,
    deviceContainer = Color(0xFF0B3B36),
    onDeviceContainer = Color(0xFFB7F5EC),
    cloud = IndigoLight,
    cloudContainer = Color(0xFF262463),
    onCloudContainer = Color(0xFFE0E7FF),
    private = AmberLight,
    privateContainer = Color(0xFF3D2A06),
    userBubble = Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))),
    onUserBubble = Color.White,
)

private val LocalRouterColors = staticCompositionLocalOf { LightRouterColors }

object RouterTheme {
    val colors: RouterColors
        @Composable @ReadOnlyComposable get() = LocalRouterColors.current
}

private val Light = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B6B),
    secondary = Teal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCF5EF),
    onSecondaryContainer = Color(0xFF00423B),
    tertiary = Amber,
    background = Color(0xFFF7F7FB),
    onBackground = Color(0xFF16161D),
    surface = Color(0xFFF7F7FB),
    onSurface = Color(0xFF16161D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F1F7),
    surfaceContainer = Color(0xFFEBEBF3),
    surfaceContainerHigh = Color(0xFFE4E4EE),
    surfaceContainerHighest = Color(0xFFDDDDE8),
    onSurfaceVariant = Color(0xFF5B5B6B),
    outline = Color(0xFFB9B9C8),
    outlineVariant = Color(0xFFDCDCE6),
    error = Color(0xFFC0262D),
    errorContainer = Color(0xFFFDE2E1),
    onErrorContainer = Color(0xFF5F0B0F),
)

private val Dark = darkColorScheme(
    primary = IndigoLight,
    onPrimary = Color(0xFF1E1B6B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = TealLight,
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF0B3B36),
    onSecondaryContainer = Color(0xFFB7F5EC),
    tertiary = AmberLight,
    background = Color(0xFF0F0F15),
    onBackground = Color(0xFFE7E7F0),
    surface = Color(0xFF0F0F15),
    onSurface = Color(0xFFE7E7F0),
    surfaceContainerLowest = Color(0xFF0A0A0F),
    surfaceContainerLow = Color(0xFF16161E),
    surfaceContainer = Color(0xFF1B1B24),
    surfaceContainerHigh = Color(0xFF23232E),
    surfaceContainerHighest = Color(0xFF2C2C38),
    onSurfaceVariant = Color(0xFFA9A9BC),
    outline = Color(0xFF4A4A5C),
    outlineVariant = Color(0xFF2E2E3B),
    error = Color(0xFFFF8A8A),
    errorContainer = Color(0xFF4A1416),
    onErrorContainer = Color(0xFFFFDAD8),
)

/** Rounder than the app's default: pills for chips and buttons, soft 24dp cards. */
private val RouterShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Day 14's own look, light and dark: indigo cloud, teal phone, amber private. */
@Composable
fun RouterTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val base = Typography()
    val typography = base.copy(
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    )
    CompositionLocalProvider(LocalRouterColors provides if (darkTheme) DarkRouterColors else LightRouterColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) Dark else Light,
            shapes = RouterShapes,
            typography = typography,
            content = content,
        )
    }
}
