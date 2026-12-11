package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * Mirrors the Android system's reduced-motion accessibility setting (ANIMATOR_DURATION_SCALE == 0f).
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

private val MyNovelsColorScheme = darkColorScheme(
    primary = TemporalBlue,
    onPrimary = PureWhite,
    primaryContainer = DeepMysticalBlue,
    onPrimaryContainer = AstralMist,
    secondary = ElectricCyan,
    onSecondary = TrueBlack,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = AstralMist,
    tertiary = WarmAmber,
    onTertiary = TrueBlack,
    background = TrueBlack,
    onBackground = TextPrimary,
    surface = SurfaceDark,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = SubtleBorder,
    outlineVariant = SubtleDivider,
    error = ErrorCrimson,
    onError = TrueBlack
)

private val MyNovelsShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyNovelsTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = MyNovelsColorScheme,
            typography = MyNovelsTypography,
            shapes = MyNovelsShapes,
            content = content
        )
    }
}
