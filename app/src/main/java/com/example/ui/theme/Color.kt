package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.engine.NumberSystemFamily

// Light Theme Palette
val LightBackground = Color(0xFFF3F6FB)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7EEF8)
val LightKeySurface = Color(0xFFEFF4FA)
val LightKeyElevated = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceMuted = Color(0xFF475569)
val LightOutline = Color(0xFFCBD5E1)

val LightPrimary = Color(0xFF0284C7)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD8F0FE)
val LightOnPrimaryContainer = Color(0xFF082F49)

val LightSecondary = Color(0xFF0D9488)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFCCFBF1)
val LightOnSecondaryContainer = Color(0xFF042F2E)

val LightTertiary = Color(0xFFD97706)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFEF3C7)
val LightOnTertiaryContainer = Color(0xFF451A03)

val LightError = Color(0xFFDC2626)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF7F1D1D)

// Dark Theme Palette
val DarkBackground = Color(0xFF090F1D)
val DarkSurface = Color(0xFF111A2E)
val DarkSurfaceVariant = Color(0xFF1A2642)
val DarkKeySurface = Color(0xFF1C2944)
val DarkKeyElevated = Color(0xFF243456)
val DarkOnSurface = Color(0xFFF8FAFC)
val DarkOnSurfaceMuted = Color(0xFF94A3B8)
val DarkOutline = Color(0xFF2E3E61)

val DarkPrimary = Color(0xFF38BDF8)
val DarkOnPrimary = Color(0xFF062033)
val DarkPrimaryContainer = Color(0xFF0C3554)
val DarkOnPrimaryContainer = Color(0xFFBAE6FD)

val DarkSecondary = Color(0xFF2DD4BF)
val DarkOnSecondary = Color(0xFF042F2E)
val DarkSecondaryContainer = Color(0xFF114440)
val DarkOnSecondaryContainer = Color(0xFF99F6E4)

val DarkTertiary = Color(0xFFFBBF24)
val DarkOnTertiary = Color(0xFF422006)
val DarkTertiaryContainer = Color(0xFF4B3007)
val DarkOnTertiaryContainer = Color(0xFFFDE68A)

val DarkError = Color(0xFFF87171)
val DarkErrorContainer = Color(0xFF450A0A)
val DarkOnErrorContainer = Color(0xFFFECACA)

// Number System Color Coding
data class SystemAccentColors(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

fun numberSystemColors(family: NumberSystemFamily, darkTheme: Boolean): SystemAccentColors {
    return when (family) {
        NumberSystemFamily.STANDARD -> if (darkTheme) {
            SystemAccentColors(
                accent = Color(0xFF38BDF8),
                container = Color(0xFF0C3554),
                onContainer = Color(0xFFBAE6FD),
            )
        } else {
            SystemAccentColors(
                accent = Color(0xFF0284C7),
                container = Color(0xFFE0F2FE),
                onContainer = Color(0xFF075985),
            )
        }

        NumberSystemFamily.BIJECTIVE -> if (darkTheme) {
            SystemAccentColors(
                accent = Color(0xFF34D399),
                container = Color(0xFF0B3B2E),
                onContainer = Color(0xFFA7F3D0),
            )
        } else {
            SystemAccentColors(
                accent = Color(0xFF059669),
                container = Color(0xFFD1FAE5),
                onContainer = Color(0xFF065F46),
            )
        }

        NumberSystemFamily.BALANCED_TERNARY -> if (darkTheme) {
            SystemAccentColors(
                accent = Color(0xFFFBBF24),
                container = Color(0xFF4A2F07),
                onContainer = Color(0xFFFDE68A),
            )
        } else {
            SystemAccentColors(
                accent = Color(0xFFD97706),
                container = Color(0xFFFEF3C7),
                onContainer = Color(0xFF92400E),
            )
        }

        NumberSystemFamily.BASE_DEL -> if (darkTheme) {
            SystemAccentColors(
                accent = Color(0xFFA78BFA),
                container = Color(0xFF2E1E59),
                onContainer = Color(0xFFDDD6FE),
            )
        } else {
            SystemAccentColors(
                accent = Color(0xFF7C3AED),
                container = Color(0xFFEDE9FE),
                onContainer = Color(0xFF5B21B6),
            )
        }
    }
}
