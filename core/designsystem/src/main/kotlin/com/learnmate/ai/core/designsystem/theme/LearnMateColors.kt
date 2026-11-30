package com.learnmate.ai.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Core brand palette for LEARNMATE AI.
 * - Primary: #1D4ED8
 * - Background: #F8FAFC
 * - Accent: #14B8A6
 * - Text: #0F172A
 */
object LearnMateColors {
    val Primary = Color(0xFF1D4ED8)
    val OnPrimary = Color(0xFFFFFFFF)
    val PrimaryContainer = Color(0xFFDBEAFE)
    val OnPrimaryContainer = Color(0xFF1E3A8A)

    val Accent = Color(0xFF14B8A6)
    val OnAccent = Color(0xFFFFFFFF)
    val AccentContainer = Color(0xFFCCFBF1)
    val OnAccentContainer = Color(0xFF115E59)

    val Background = Color(0xFFF8FAFC)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceVariant = Color(0xFFF1F5F9)

    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF475569)
    val Outline = Color(0xFFCBD5E1)

    val Success = Color(0xFF059669)
    val Warning = Color(0xFFD97706)
    val Error = Color(0xFFDC2626)

    // Dark surface counterparts retaining high contrast for low-light study.
    val DarkBackground = Color(0xFF0B1120)
    val DarkSurface = Color(0xFF111827)
    val DarkSurfaceVariant = Color(0xFF1E293B)
    val DarkPrimary = Color(0xFF60A5FA)
    val DarkOnPrimary = Color(0xFF0F172A)
    val DarkTextPrimary = Color(0xFFF8FAFC)
    val DarkTextSecondary = Color(0xFF94A3B8)
    val DarkOutline = Color(0xFF334155)
}

internal val LightColorScheme = lightColorScheme(
    primary = LearnMateColors.Primary,
    onPrimary = LearnMateColors.OnPrimary,
    primaryContainer = LearnMateColors.PrimaryContainer,
    onPrimaryContainer = LearnMateColors.OnPrimaryContainer,
    secondary = LearnMateColors.Accent,
    onSecondary = LearnMateColors.OnAccent,
    secondaryContainer = LearnMateColors.AccentContainer,
    onSecondaryContainer = LearnMateColors.OnAccentContainer,
    tertiary = LearnMateColors.Accent,
    background = LearnMateColors.Background,
    onBackground = LearnMateColors.TextPrimary,
    surface = LearnMateColors.Surface,
    onSurface = LearnMateColors.TextPrimary,
    surfaceVariant = LearnMateColors.SurfaceVariant,
    onSurfaceVariant = LearnMateColors.TextSecondary,
    outline = LearnMateColors.Outline,
    error = LearnMateColors.Error,
    onError = Color.White
)

internal val DarkColorScheme = darkColorScheme(
    primary = LearnMateColors.DarkPrimary,
    onPrimary = LearnMateColors.DarkOnPrimary,
    primaryContainer = LearnMateColors.OnPrimaryContainer,
    onPrimaryContainer = LearnMateColors.PrimaryContainer,
    secondary = LearnMateColors.Accent,
    onSecondary = LearnMateColors.DarkOnPrimary,
    secondaryContainer = LearnMateColors.OnAccentContainer,
    onSecondaryContainer = LearnMateColors.AccentContainer,
    tertiary = LearnMateColors.Accent,
    background = LearnMateColors.DarkBackground,
    onBackground = LearnMateColors.DarkTextPrimary,
    surface = LearnMateColors.DarkSurface,
    onSurface = LearnMateColors.DarkTextPrimary,
    surfaceVariant = LearnMateColors.DarkSurfaceVariant,
    onSurfaceVariant = LearnMateColors.DarkTextSecondary,
    outline = LearnMateColors.DarkOutline,
    error = Color(0xFFF87171),
    onError = LearnMateColors.DarkOnPrimary
)
