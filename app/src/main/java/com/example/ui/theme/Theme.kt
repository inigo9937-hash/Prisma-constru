package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PrismaLightColorScheme = lightColorScheme(
    primary = SafetyAmber,
    onPrimary = Color(0xFF1C1917),
    primaryContainer = SafetyAmberSoft,
    onPrimaryContainer = SafetyAmberInk,
    secondary = SlateInk,
    onSecondary = Color.White,
    secondaryContainer = SlateSurfaceSubtle,
    onSecondaryContainer = SlateInk,
    tertiary = SafetyAmberDark,
    onTertiary = Color.White,
    background = SlateBackground,
    onBackground = SlateInk,
    surface = SlateSurface,
    onSurface = SlateInk,
    surfaceVariant = SlateSurfaceSubtle,
    onSurfaceVariant = SlateMuted,
    outline = SlateLine,
    outlineVariant = Color(0xFFCBD5E1),
    error = SemRed,
    onError = Color.White,
    errorContainer = SemRedBg,
    onErrorContainer = SemRed,
)

val PrismaShapes = Shapes(
    small = RoundedCornerShape(9.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun PrismaErgoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PrismaLightColorScheme,
        typography = PrismaTypography,
        shapes = PrismaShapes,
        content = content,
    )
}
