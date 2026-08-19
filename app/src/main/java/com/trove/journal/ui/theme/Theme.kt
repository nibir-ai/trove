package com.trove.journal.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class ExtendedTroveColors(
    val bg: Color,
    val surface: Color,
    val surfaceCard: Color,
    val surfaceVariant: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val sage: Color,
    val sageContainer: Color,
    val coral: Color,
    val coralContainer: Color,
    val indigo: Color,
    val indigoContainer: Color,
    val amber: Color,
    val amberContainer: Color,
    val danger: Color,
    val isDark: Boolean
)

val LocalTroveColors = staticCompositionLocalOf {
    ExtendedTroveColors(
        bg = LightBackground,
        surface = LightSurface,
        surfaceCard = LightSurfaceCard,
        surfaceVariant = LightSurfaceVariant,
        border = LightBorder,
        textPrimary = LightTextPrimary,
        textSecondary = LightTextSecondary,
        textTertiary = LightTextTertiary,
        sage = TroveSageLight,
        sageContainer = TroveSageContainerLight,
        coral = TroveCoral,
        coralContainer = TroveCoralLight,
        indigo = TroveIndigo,
        indigoContainer = TroveIndigoLight,
        amber = TroveAmber,
        amberContainer = TroveAmberLight,
        danger = TroveDangerLight,
        isDark = false
    )
}

private val LightExtended = ExtendedTroveColors(
    bg = LightBackground,
    surface = LightSurface,
    surfaceCard = LightSurfaceCard,
    surfaceVariant = LightSurfaceVariant,
    border = LightBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textTertiary = LightTextTertiary,
    sage = TroveSageLight,
    sageContainer = TroveSageContainerLight,
    coral = TroveCoral,
    coralContainer = TroveCoralLight,
    indigo = TroveIndigo,
    indigoContainer = TroveIndigoLight,
    amber = TroveAmber,
    amberContainer = TroveAmberLight,
    danger = TroveDangerLight,
    isDark = false
)

private val DarkExtended = ExtendedTroveColors(
    bg = DarkBackground,
    surface = DarkSurface,
    surfaceCard = DarkSurfaceCard,
    surfaceVariant = DarkSurfaceVariant,
    border = DarkBorder,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textTertiary = DarkTextTertiary,
    sage = TroveSageDark,
    sageContainer = TroveSageContainerDark,
    coral = TroveCoral,
    coralContainer = TroveCoralDark,
    indigo = TroveIndigo,
    indigoContainer = TroveIndigoDark,
    amber = TroveAmber,
    amberContainer = TroveAmberDark,
    danger = TroveDangerDark,
    isDark = true
)

private val LightMaterialColorScheme = lightColorScheme(
    primary = TroveSageLight,
    onPrimary = Color.White,
    primaryContainer = TroveSageContainerLight,
    onPrimaryContainer = LightTextPrimary,
    secondary = TroveCoral,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    error = TroveDangerLight
)

private val DarkMaterialColorScheme = darkColorScheme(
    primary = TroveSageDark,
    onPrimary = DarkBackground,
    primaryContainer = TroveSageContainerDark,
    onPrimaryContainer = DarkTextPrimary,
    secondary = TroveCoral,
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
    error = TroveDangerDark
)

@Composable
fun TroveTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) DarkExtended else LightExtended
    val materialScheme = if (darkTheme) DarkMaterialColorScheme else LightMaterialColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = extendedColors.bg.toArgb()
            window.navigationBarColor = extendedColors.bg.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalTroveColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = TroveTypography,
            content = content
        )
    }
}
