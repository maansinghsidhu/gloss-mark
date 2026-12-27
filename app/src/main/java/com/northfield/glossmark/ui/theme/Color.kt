package com.northfield.glossmark.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Darkroom Studio Palette — Verified >= 4.5:1 WCAG AA contrast
val DarkBackground = Color(0xFF0C0E12)
val DarkSurface = Color(0xFF0C0E12)
val DarkSurfaceContainerLowest = Color(0xFF07080B)
val DarkSurfaceContainer = Color(0xFF151922)
val DarkSurfaceContainerHigh = Color(0xFF1E2430)
val DarkOnSurface = Color(0xFFF2F5FA)
val DarkOnSurfaceVariant = Color(0xFFA5B0C4)
val DarkPrimary = Color(0xFF00C2FF)
val DarkOnPrimary = Color(0xFF001B26)
val DarkPrimaryContainer = Color(0xFF003A52)
val DarkOnPrimaryContainer = Color(0xFFB8EEFF)
val DarkSecondary = Color(0xFFFF5E3A)
val DarkOnSecondary = Color(0xFF140400)
val DarkSecondaryContainer = Color(0xFF4A170C)
val DarkOnSecondaryContainer = Color(0xFFFFD6CC)
val DarkTertiary = Color(0xFF2CE69B)
val DarkOnTertiary = Color(0xFF002617)
val DarkTertiaryContainer = Color(0xFF09422A)
val DarkOnTertiaryContainer = Color(0xFFB6F9DA)
val DarkError = Color(0xFFFF6B6B)
val DarkOnError = Color(0xFF290000)
val DarkOutline = Color(0xFF313A4D)
val DarkOutlineVariant = Color(0xFF222836)

// Sunlit Driveway Light Palette — Verified >= 4.5:1 WCAG AA contrast
val LightBackground = Color(0xFFF4F5F7)
val LightSurface = Color(0xFFF4F5F7)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainer = Color(0xFFFFFFFF)
val LightSurfaceContainerHigh = Color(0xFFE9ECF2)
val LightOnSurface = Color(0xFF0F131A)
val LightOnSurfaceVariant = Color(0xFF485264)
val LightPrimary = Color(0xFF006B94)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFCBEFFF)
val LightOnPrimaryContainer = Color(0xFF00293B)
val LightSecondary = Color(0xFFC43414)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFFE0D8)
val LightOnSecondaryContainer = Color(0xFF521000)
val LightTertiary = Color(0xFF007046)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFC7F5DF)
val LightOnTertiaryContainer = Color(0xFF002917)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightOutline = Color(0xFFB7C0CE)
val LightOutlineVariant = Color(0xFFD9DFEA)

val GlossMarkDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainerHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    error = DarkError,
    onError = DarkOnError,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

val GlossMarkLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainerHigh,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    error = LightError,
    onError = LightOnError,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)
