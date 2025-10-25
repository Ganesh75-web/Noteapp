package com.example.quicknotes.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Material 3 Dark Theme Colors
val DarkBackground = Color(0xFF121212)
val DarkSurface = Color(0xFF1E1E1E)
val DarkOnSurface = Color(0xFFE6E1E5)
val DarkOnSurfaceVariant = Color(0xFFCAC4D0)
val DarkPrimary = Color(0xFF4285F4)
val DarkOnPrimary = Color(0xFF000000)
val DarkRating = Color(0xFFFFD700)

// Light Theme Colors (for completeness)
val LightBackground = Color(0xFFF8F9FA)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF1C1B1F)
val LightOnSurfaceVariant = Color(0xFF49454F)
val LightPrimary = Color(0xFF4285F4)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightRating = Color(0xFFFFD700)

// Custom Color Scheme
val QuickNotesColors = darkColorScheme(
    background = DarkBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    onSurfaceVariant = DarkOnSurfaceVariant,
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    secondary = DarkRating,
    onSecondary = DarkBackground
)

val QuickNotesLightColors = lightColorScheme(
    background = LightBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    onSurfaceVariant = LightOnSurfaceVariant,
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    secondary = LightRating,
    onSecondary = LightBackground
)
