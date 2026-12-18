package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class StudioTokens(
    val borderColor: Color,
    val shadowColor: Color,
    val borderWidth: Dp,
    val borderWidthStrong: Dp,
    val shadowOffset: Dp,
    val coral: Color,
    val coralSoft: Color,
    val teal: Color,
    val tealSoft: Color,
    val yellow: Color,
    val yellowSoft: Color,
    val ink: Color,
    val mutedText: Color,
    val cardSurface: Color,
    val elevatedSurface: Color,
    val isDark: Boolean
)

val LocalStudioTokens = staticCompositionLocalOf {
    StudioTokens(
        borderColor = InkBlack,
        shadowColor = InkBlack,
        borderWidth = 2.dp,
        borderWidthStrong = 3.dp,
        shadowOffset = 4.dp,
        coral = CoralPunch,
        coralSoft = CoralSoft,
        teal = TealBright,
        tealSoft = TealSoft,
        yellow = SunYellow,
        yellowSoft = YellowSoft,
        ink = InkBlack,
        mutedText = InkMuted,
        cardSurface = CrispWhite,
        elevatedSurface = CreamElevated,
        isDark = false
    )
}

private val LightStudioColorScheme = lightColorScheme(
    primary = CoralPunch,
    onPrimary = CrispWhite,
    primaryContainer = CoralSoft,
    onPrimaryContainer = InkBlack,
    secondary = TealBright,
    onSecondary = InkBlack,
    secondaryContainer = TealSoft,
    onSecondaryContainer = InkBlack,
    tertiary = SunYellow,
    onTertiary = InkBlack,
    tertiaryContainer = YellowSoft,
    onTertiaryContainer = InkBlack,
    background = CreamCanvas,
    onBackground = InkBlack,
    surface = CrispWhite,
    onSurface = InkBlack,
    surfaceVariant = CreamElevated,
    onSurfaceVariant = InkMuted,
    outline = InkBlack,
    outlineVariant = WarmBorderSubtle,
    error = AlertBannerRed,
    onError = CrispWhite
)

private val DarkStudioColorScheme = darkColorScheme(
    primary = CoralPunch,
    onPrimary = CrispWhite,
    primaryContainer = Color(0xFF4C2229),
    onPrimaryContainer = CreamCanvas,
    secondary = TealBright,
    onSecondary = ObsidianBg,
    secondaryContainer = Color(0xFF143C39),
    onSecondaryContainer = CreamCanvas,
    tertiary = SunYellow,
    onTertiary = ObsidianBg,
    tertiaryContainer = Color(0xFF463700),
    onTertiaryContainer = CreamCanvas,
    background = ObsidianBg,
    onBackground = CreamCanvas,
    surface = ObsidianSurface,
    onSurface = CreamCanvas,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = ObsidianMuted,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF3E3A35),
    error = CoralPunch,
    onError = ObsidianBg
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun FileStudioTheme(
    darkTheme: Boolean = false,
    highContrastBorders: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkStudioColorScheme else LightStudioColorScheme
    val tokens = if (darkTheme) {
        StudioTokens(
            borderColor = ObsidianBorder,
            shadowColor = Color(0xFF000000),
            borderWidth = if (highContrastBorders) 3.dp else 2.dp,
            borderWidthStrong = 3.dp,
            shadowOffset = 4.dp,
            coral = CoralPunch,
            coralSoft = Color(0xFF4C2229),
            teal = TealBright,
            tealSoft = Color(0xFF143C39),
            yellow = SunYellow,
            yellowSoft = Color(0xFF463700),
            ink = CreamCanvas,
            mutedText = ObsidianMuted,
            cardSurface = ObsidianSurface,
            elevatedSurface = ObsidianElevated,
            isDark = true
        )
    } else {
        StudioTokens(
            borderColor = InkBlack,
            shadowColor = InkBlack,
            borderWidth = if (highContrastBorders) 3.dp else 2.dp,
            borderWidthStrong = 3.dp,
            shadowOffset = 4.dp,
            coral = CoralPunch,
            coralSoft = CoralSoft,
            teal = TealBright,
            tealSoft = TealSoft,
            yellow = SunYellow,
            yellowSoft = YellowSoft,
            ink = InkBlack,
            mutedText = InkMuted,
            cardSurface = CrispWhite,
            elevatedSurface = CreamElevated,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalStudioTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = StudioShapes,
            content = content
        )
    }
}
