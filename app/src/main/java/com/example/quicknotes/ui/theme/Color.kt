package com.example.quicknotes.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Material 3 Dark Theme Colors (Updated to match Stitch design)
val DarkBackground = Color(0xFF000000) // Pure black background
val DarkSurface = Color(0xFF1C1C1E) // Sheet/Surface background
val DarkOnSurface = Color(0xFFE6E1E5)
val DarkOnSurfaceVariant = Color(0xFF8E8E93) // Text gray
val DarkPrimary = Color(0xFF0A84FF) // iOS Blue
val DarkOnPrimary = Color(0xFFFFFFFF)
val DarkRating = Color(0xFFFFD60A) // Updated star yellow

// Additional colors for Stitch design
val SheetBackground = Color(0xFF1C1C1E)
val InputBackground = Color(0xFF2C2C2E)
val InputBorder = Color(0xFF3A3A3C)
val IOSBlue = Color(0xFF0A84FF)
val StarYellow = Color(0xFFFFD60A)
val HandleGray = Color(0xFF454546)
val TextGray = Color(0xFF8E8E93)
val FABBlue = Color(0xFF2F80ED)
val InputBorderDark = Color(0xFF38383A)

// Light Theme Colors (for completeness)
val LightBackground = Color(0xFFF8F9FA)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF1C1B1F)
val LightOnSurfaceVariant = Color(0xFF49454F)
val LightPrimary = Color(0xFF4285F4)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightRating = Color(0xFFFFD700)

// Custom Color Scheme (Updated with new colors)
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
