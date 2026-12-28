package com.nova.paymentannouncer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * NOVA Aura Fusion design tokens.
 * Strictly white canvas, Electric Blue (#2563EB), Light Blue (#60A5FA), and slate neutrals.
 * Zero cyan hues.
 */
object NovaColors {
    val White = Color(0xFFFFFFFF)
    val CanvasSubtle = Color(0xFFF8FAFC)
    val SurfaceTint = Color(0xFFEFF6FF)
    val ElectricBlue = Color(0xFF2563EB)
    val ElectricBluePressed = Color(0xFF1D4ED8)
    val LightBlue = Color(0xFF60A5FA)
    val BlueBorder = Color(0xFFBFDBFE)
    val Border = Color(0xFFE2E8F0)
    val Ink = Color(0xFF0F172A)
    val InkSecondary = Color(0xFF475569)
    val InkMuted = Color(0xFF64748B)
    val SafeGreen = Color(0xFF15803D)
    val SafeGreenBg = Color(0xFFF0FDF4)
    val WarnAmber = Color(0xFFB45309)
    val WarnAmberBg = Color(0xFFFFFBEB)
    val DangerRed = Color(0xFFB91C1C)
    val DangerRedBg = Color(0xFFFEF2F2)
}

private val NovaLightScheme = lightColorScheme(
    primary = NovaColors.ElectricBlue,
    onPrimary = NovaColors.White,
    primaryContainer = NovaColors.SurfaceTint,
    onPrimaryContainer = NovaColors.ElectricBlue,
    secondary = NovaColors.LightBlue,
    onSecondary = NovaColors.Ink,
    secondaryContainer = NovaColors.SurfaceTint,
    onSecondaryContainer = NovaColors.Ink,
    background = NovaColors.White,
    onBackground = NovaColors.Ink,
    surface = NovaColors.White,
    onSurface = NovaColors.Ink,
    surfaceVariant = NovaColors.CanvasSubtle,
    onSurfaceVariant = NovaColors.InkSecondary,
    outline = NovaColors.Border,
    outlineVariant = NovaColors.BlueBorder,
    error = NovaColors.DangerRed,
    onError = NovaColors.White
)

private val NovaTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
        color = NovaColors.Ink
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
        color = NovaColors.Ink
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = NovaColors.Ink
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = NovaColors.Ink
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = NovaColors.InkSecondary
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = NovaColors.InkMuted
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun NovaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaLightScheme,
        typography = NovaTypography,
        content = content
    )
}
