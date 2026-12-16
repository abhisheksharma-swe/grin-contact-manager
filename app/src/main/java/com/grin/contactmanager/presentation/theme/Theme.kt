package com.grin.contactmanager.presentation.theme

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.luminance
import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = Indigo, onPrimary = White,
    primaryContainer = Lavender, onPrimaryContainer = Indigo,
    secondary = Indigo, onSecondary = White,
    secondaryContainer = Lavender, onSecondaryContainer = Indigo,
    background = Page, onBackground = Navy,
    surface = Page, onSurface = Navy,
    surfaceVariant = FieldFill, onSurfaceVariant = Muted,
    surfaceContainerLowest = White, surfaceContainerLow = White,
    surfaceContainer = White, surfaceContainerHigh = White, surfaceContainerHighest = Lavender,
    outline = Color(0xFFCFCBEA), outlineVariant = Hairline,
    error = Red, onError = White, errorContainer = RedSoft, onErrorContainer = Color(0xFF8F1D21),
)

private val DarkColors = darkColorScheme(
    primary = DarkPrimary, onPrimary = DarkOnPrimary,
    primaryContainer = DarkSurfaceHigh, onPrimaryContainer = DarkPrimary,
    secondary = DarkPrimary, onSecondary = DarkOnPrimary,
    secondaryContainer = DarkSurfaceHigh, onSecondaryContainer = DarkPrimary,
    background = DarkBackground, onBackground = DarkText,
    surface = DarkBackground, onSurface = DarkText,
    surfaceVariant = DarkSurface, onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = DarkBackground, surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface, surfaceContainerHigh = DarkSurface, surfaceContainerHighest = DarkSurfaceHigh,
    outline = DarkBorder, outlineVariant = DarkBorder,
    error = Color(0xFFFF8A8D), onError = Color(0xFF4A0B0D),
    errorContainer = Color(0xFF4A1517), onErrorContainer = Color(0xFFFFC9CA),
)

/** Colours that Material has no slot for. */
object GrinColors {
    val success = Green
    val star = Gold
    val heroStart = Indigo
    val heroEnd = IndigoLight
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(Dimensions.CornerSm),
    small = RoundedCornerShape(Dimensions.CornerSm),
    medium = RoundedCornerShape(Dimensions.CornerMd),
    large = RoundedCornerShape(Dimensions.CornerLg),
    extraLarge = RoundedCornerShape(Dimensions.CornerXl),
)

/** How many purple headers are currently behind the status bar. They need light icons. */
private var heroHeaders = 0

/**
 * Switches the status bar to light icons while [active], for screens whose top is a purple header.
 * Counted rather than saved and restored, because during a transition two screens are composed at once.
 */
@Composable
fun HeroStatusBar(active: Boolean = true) {
    val view = LocalView.current
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    if (view.isInEditMode || !active) return
    DisposableEffect(view, darkTheme) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        heroHeaders++
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            heroHeaders--
            if (heroHeaders == 0) controller?.isAppearanceLightStatusBars = !darkTheme
        }
    }
}

@Composable
fun GrinTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme && heroHeaders == 0
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
