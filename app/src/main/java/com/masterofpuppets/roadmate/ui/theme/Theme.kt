package com.masterofpuppets.roadmate.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = RoadPrimary,
    onPrimary = RoadOnPrimary,
    primaryContainer = RoadPrimaryContainer,
    onPrimaryContainer = RoadOnPrimaryContainer,
    secondary = RoadSecondary,
    onSecondary = RoadOnSecondary,
    secondaryContainer = RoadSecondaryContainer,
    onSecondaryContainer = RoadOnSecondaryContainer,
    tertiary = RoadTertiary,
    onTertiary = RoadOnTertiary,
    tertiaryContainer = RoadTertiaryContainer,
    onTertiaryContainer = RoadOnTertiaryContainer,
    error = RoadError,
    onError = RoadOnError,
    errorContainer = RoadErrorContainer,
    onErrorContainer = RoadOnErrorContainer,
    background = RoadDarkBackground,
    onBackground = RoadDarkOnBackground,
    surface = RoadDarkSurface,
    onSurface = RoadDarkOnSurface,
    surfaceVariant = RoadDarkSurfaceVariant,
    onSurfaceVariant = RoadDarkOnSurfaceVariant,
    outline = RoadDarkOutline,
    outlineVariant = RoadDarkOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
    primary = RoadPrimaryContainer,
    onPrimary = RoadLightSurface,
    primaryContainer = RoadPrimary,
    onPrimaryContainer = RoadOnPrimary,
    secondary = RoadSecondaryContainer,
    onSecondary = RoadLightSurface,
    secondaryContainer = RoadSecondary,
    onSecondaryContainer = RoadOnSecondary,
    tertiary = RoadTertiaryContainer,
    onTertiary = RoadLightSurface,
    tertiaryContainer = RoadTertiary,
    onTertiaryContainer = RoadOnTertiary,
    error = RoadError,
    onError = RoadOnError,
    errorContainer = RoadErrorContainer,
    onErrorContainer = RoadOnErrorContainer,
    background = RoadLightBackground,
    onBackground = RoadLightOnBackground,
    surface = RoadLightSurface,
    onSurface = RoadLightOnSurface,
    surfaceVariant = RoadLightSurfaceVariant,
    onSurfaceVariant = RoadLightOnSurfaceVariant,
    outline = RoadLightOutline,
    outlineVariant = RoadLightOutlineVariant,
)

@Composable
fun RoadMateTheme(
    darkTheme: Boolean = true, // Default to true for motorcycle / auto high-contrast
    dynamicColor: Boolean = false, // High contrast brand colors default
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.background.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
