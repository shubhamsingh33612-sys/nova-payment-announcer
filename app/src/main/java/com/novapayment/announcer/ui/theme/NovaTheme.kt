package com.novapayment.announcer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Aura Fusion palette — White, Electric Blue (#2563EB), Light Blue (#60A5FA). Zero cyan.
val NovaWhite = Color(0xFFFFFFFF)
val NovaSurface = Color(0xFFF8FAFC)
val NovaBorder = Color(0xFFE2E8F0)
val NovaElectricBlue = Color(0xFF2563EB)
val NovaLightBlue = Color(0xFF60A5FA)
val NovaSoftBlue = Color(0xFFEFF6FF)
val NovaInk = Color(0xFF0F172A)
val NovaMuted = Color(0xFF64748B)
val NovaWarning = Color(0xFFB45309)
val NovaWarningBg = Color(0xFFFFFBEB)
val NovaError = Color(0xFFB91C1C)

private val NovaLightScheme = lightColorScheme(
    primary = NovaElectricBlue,
    onPrimary = NovaWhite,
    primaryContainer = NovaSoftBlue,
    onPrimaryContainer = NovaElectricBlue,
    secondary = NovaLightBlue,
    onSecondary = NovaInk,
    background = NovaWhite,
    onBackground = NovaInk,
    surface = NovaWhite,
    onSurface = NovaInk,
    surfaceVariant = NovaSurface,
    onSurfaceVariant = NovaMuted,
    outline = NovaBorder,
    error = NovaError
)

@Composable
fun NovaAuraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NovaLightScheme,
        content = content
    )
}
