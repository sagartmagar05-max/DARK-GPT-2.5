package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.compose.foundation.shape.RoundedCornerShape

private val DarkGptColorScheme = darkColorScheme(
    primary = NeonViolet,
    onPrimary = Color(0xFF1A0033),
    primaryContainer = VioletContainer,
    onPrimaryContainer = OnVioletContainer,
    secondary = CyberTeal,
    onSecondary = Color(0xFF002022),
    secondaryContainer = TealContainer,
    onSecondaryContainer = CyberTeal,
    tertiary = PlasmaMagenta,
    onTertiary = Color(0xFF28002E),
    background = DarkObsidian,
    onBackground = SilverText,
    surface = DarkSurface,
    onSurface = SilverText,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = MutedSilver,
    surfaceContainerLowest = DarkObsidian,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceElevated,
    surfaceContainerHigh = DarkSurfaceBright,
    outline = DarkOutline,
    outlineVariant = Color(0xFF241D3D),
    error = StatusError,
    onError = Color(0xFF2B0011)
)

val DarkGptShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun DarkGptTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = DarkGptColorScheme,
        typography = DarkGptTypography,
        shapes = DarkGptShapes,
        content = content
    )
}
