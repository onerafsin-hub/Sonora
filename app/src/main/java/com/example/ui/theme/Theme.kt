package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SonoraDarkColorScheme = darkColorScheme(
    primary = SonoraEmerald,
    onPrimary = SonoraOnEmerald,
    primaryContainer = SonoraEmeraldContainer,
    onPrimaryContainer = SonoraEmerald,
    secondary = SonoraCyan,
    onSecondary = Color(0xFF041C2B),
    secondaryContainer = SonoraCyanContainer,
    onSecondaryContainer = SonoraCyan,
    tertiary = SonoraAmber,
    onTertiary = Color(0xFF2B1900),
    background = SonoraBg,
    onBackground = SonoraTextPrimary,
    surface = SonoraSurfaceLow,
    onSurface = SonoraTextPrimary,
    surfaceVariant = SonoraSurface,
    onSurfaceVariant = SonoraTextSecondary,
    surfaceContainerLowest = SonoraSurfaceLowest,
    surfaceContainerLow = SonoraSurfaceLow,
    surfaceContainer = SonoraSurface,
    surfaceContainerHigh = SonoraSurfaceHigh,
    surfaceContainerHighest = SonoraSurfaceHighest,
    outline = SonoraOutline,
    outlineVariant = SonoraOutlineSubtle,
    error = SonoraRose,
    onError = Color(0xFF2E0710),
)

private val SonoraLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF5E2),
    onPrimaryContainer = Color(0xFF063D25),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6EFFE),
    onSecondaryContainer = Color(0xFF073B59),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceLow,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightSurfaceLow,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = Color(0xFFCDD8D4),
    outline = LightOutline,
    outlineVariant = Color(0xFFDFE8E5),
    error = Color(0xFFDC2626),
    onError = Color.White,
)

val SonoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun SonoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) SonoraDarkColorScheme else SonoraLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SonoraTypography,
        shapes = SonoraShapes,
        content = content
    )
}
