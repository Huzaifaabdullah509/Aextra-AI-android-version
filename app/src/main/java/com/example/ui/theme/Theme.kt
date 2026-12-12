package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalSvPalette = staticCompositionLocalOf { SvHudPalette() }

val SvShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun SvAiTheme(
    darkTheme: Boolean = true,
    accentHex: String = "#00D4FF",
    content: @Composable () -> Unit
) {
    val palette = SvHudPalette.fromAccentHex(accentHex, darkTheme = darkTheme)
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.pri,
            onPrimary = Color(0xFF00141B),
            primaryContainer = palette.priGhost,
            onPrimaryContainer = palette.text,
            secondary = palette.acc,
            onSecondary = Color.White,
            secondaryContainer = palette.border,
            onSecondaryContainer = palette.white,
            tertiary = palette.acc2,
            onTertiary = Color.White,
            background = palette.bg,
            onBackground = palette.white,
            surface = palette.panel,
            onSurface = palette.white,
            surfaceVariant = palette.panel2,
            onSurfaceVariant = palette.textMed,
            surfaceContainerLowest = palette.bg,
            surfaceContainerLow = palette.panel,
            surfaceContainer = palette.panel2,
            surfaceContainerHigh = palette.priGhost,
            outline = palette.border,
            outlineVariant = palette.borderAccent,
            error = palette.red,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.pri,
            onPrimary = Color.White,
            primaryContainer = palette.priGhost,
            onPrimaryContainer = palette.text,
            secondary = palette.acc,
            onSecondary = Color.White,
            secondaryContainer = palette.border,
            onSecondaryContainer = palette.white,
            tertiary = palette.acc2,
            onTertiary = Color.White,
            background = palette.bg,
            onBackground = palette.white,
            surface = palette.panel,
            onSurface = palette.white,
            surfaceVariant = palette.panel2,
            onSurfaceVariant = palette.textMed,
            surfaceContainerLowest = palette.bg,
            surfaceContainerLow = palette.panel,
            surfaceContainer = palette.panel2,
            surfaceContainerHigh = palette.priGhost,
            outline = palette.border,
            outlineVariant = palette.borderAccent,
            error = palette.red,
            onError = Color.White
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalSvPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SvTypography,
            shapes = SvShapes,
            content = content
        )
    }
}
