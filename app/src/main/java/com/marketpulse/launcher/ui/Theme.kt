package com.marketpulse.launcher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF070C18)
val InkDeep = Color(0xFF0B1222)
val SurfaceOne = Color(0xFF111A2E)
val SurfaceTwo = Color(0xFF17233A)
val SurfaceThree = Color(0xFF1E2C47)
val StrokeColor = Color(0xFF263553)
val TextPrimary = Color(0xFFF2F6FC)
val TextSecondary = Color(0xFF98A7C2)
val TextMuted = Color(0xFF6F7F9C)
val Mint = Color(0xFF2EE6A8)
val Coral = Color(0xFFFF6B7A)
val Amber = Color(0xFFFFB84D)
val Sky = Color(0xFF5CC8FF)
val DarkOnAccent = Color(0xFF03150F)

val LauncherBackground: Brush = Brush.verticalGradient(listOf(Ink, InkDeep))

private val MarketColors = darkColorScheme(
    primary = Mint,
    onPrimary = DarkOnAccent,
    secondary = Sky,
    onSecondary = Color(0xFF04131C),
    tertiary = Amber,
    onTertiary = Color(0xFF211400),
    background = Ink,
    onBackground = TextPrimary,
    surface = SurfaceOne,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceTwo,
    onSurfaceVariant = TextSecondary,
    outline = StrokeColor,
    outlineVariant = SurfaceThree,
    error = Coral,
    onError = Color(0xFF220308),
)

val MarketTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.7.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.0.sp,
    ),
)

fun numberStyle(
    size: Int,
    weight: FontWeight = FontWeight.SemiBold,
    color: Color = TextPrimary,
): TextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = (size + 4).sp,
    color = color,
    fontFeatureSettings = "tnum",
)

@Composable
fun MarketPulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MarketColors,
        typography = MarketTypography,
        content = content,
    )
}
