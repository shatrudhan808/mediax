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

enum class AccentPreset(val displayName: String) {
    CORAL_STUDIO("Coral Studio"),
    CYBER_CYAN("Cyber Cyan"),
    VIOLET_PULSE("Violet Pulse"),
    EMERALD_HIFI("Emerald Hi-Fi")
}

enum class ThemeMode(val displayName: String) {
    DARK("Obsidian Dark"),
    LIGHT("Studio Light"),
    SYSTEM("System Default")
}

val MediaXShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MediaXTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.CORAL_STUDIO,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val (primary, secondary, tertiary) = when (accentPreset) {
        AccentPreset.CORAL_STUDIO -> Triple(CoralPrimary, CoralSecondary, CoralTertiary)
        AccentPreset.CYBER_CYAN -> Triple(CyanPrimary, CyanSecondary, CyanTertiary)
        AccentPreset.VIOLET_PULSE -> Triple(VioletPrimary, VioletSecondary, VioletTertiary)
        AccentPreset.EMERALD_HIFI -> Triple(EmeraldPrimary, EmeraldSecondary, EmeraldTertiary)
    }

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF080A0F),
            primaryContainer = primary.copy(alpha = 0.18f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color(0xFF061311),
            secondaryContainer = secondary.copy(alpha = 0.16f),
            onSecondaryContainer = secondary,
            tertiary = tertiary,
            onTertiary = Color(0xFF140D04),
            background = ObsidianBase,
            onBackground = TextPrimaryDark,
            surface = ObsidianSurface,
            onSurface = TextPrimaryDark,
            surfaceVariant = ObsidianSurfaceElevated,
            onSurfaceVariant = TextSecondaryDark,
            surfaceContainerLowest = Color(0xFF07090D),
            surfaceContainerLow = ObsidianSurface,
            surfaceContainer = ObsidianSurfaceElevated,
            surfaceContainerHigh = ObsidianSurfaceHigh,
            surfaceContainerHighest = Color(0xFF2B354C),
            outline = ObsidianOutline,
            outlineVariant = ObsidianOutlineSubtle,
            error = StatusError,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color(0xFF04221D),
            secondaryContainer = secondary.copy(alpha = 0.16f),
            onSecondaryContainer = Color(0xFF065A4C),
            tertiary = tertiary,
            background = StudioLightBase,
            onBackground = TextPrimaryLight,
            surface = StudioLightSurface,
            onSurface = TextPrimaryLight,
            surfaceVariant = StudioLightSurfaceElevated,
            onSurfaceVariant = TextSecondaryLight,
            surfaceContainerLow = StudioLightSurface,
            surfaceContainer = StudioLightSurfaceElevated,
            surfaceContainerHigh = Color(0xFFE3E7F2),
            outline = StudioLightOutline,
            outlineVariant = Color(0xFFE5E9F2),
            error = StatusError,
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MediaXTypography,
        shapes = MediaXShapes,
        content = content
    )
}
