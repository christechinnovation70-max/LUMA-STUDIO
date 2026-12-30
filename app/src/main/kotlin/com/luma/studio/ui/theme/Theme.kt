package com.luma.studio.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LumaColorScheme = darkColorScheme(
    primary = LumaAccent,
    onPrimary = LumaOnAccent,
    primaryContainer = LumaAccentDeep,
    onPrimaryContainer = LumaOnAccent,
    secondary = LumaOnSurfaceVariant,
    onSecondary = LumaBackground,
    background = LumaBackground,
    onBackground = LumaOnBackground,
    surface = LumaSurface,
    onSurface = LumaOnSurface,
    surfaceVariant = LumaSurfaceRaised,
    onSurfaceVariant = LumaOnSurfaceVariant,
    outline = LumaOutline,
    outlineVariant = LumaOutline,
    error = LumaError,
    onError = Color(0xFF2A0000),
)

/**
 * The editor is always dark, matching the iOS Photos editing experience, so the
 * scheme does not follow the system setting.
 */
@Composable
fun LumaTheme(content: @Composable () -> Unit) {
    @Suppress("UNUSED_EXPRESSION")
    isSystemInDarkTheme() // kept as documentation of the deliberate choice
    MaterialTheme(
        colorScheme = LumaColorScheme,
        typography = LumaTypography,
        content = content,
    )
}
