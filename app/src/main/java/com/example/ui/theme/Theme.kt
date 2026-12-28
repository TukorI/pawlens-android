package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = PawAmberPrimaryDark,
    onPrimary = PawAmberOnPrimaryDark,
    primaryContainer = PawAmberContainerDark,
    onPrimaryContainer = PawAmberOnContainerDark,
    secondary = PawSageSecondaryDark,
    onSecondary = PawSageOnSecondaryDark,
    secondaryContainer = PawSageContainerDark,
    onSecondaryContainer = PawSageOnContainerDark,
    tertiary = PawTealTertiaryDark,
    onTertiary = PawTealOnTertiaryDark,
    tertiaryContainer = PawTealContainerDark,
    onTertiaryContainer = PawTealOnContainerDark,
    background = PawBgDark,
    onBackground = PawOnSurfaceDark,
    surface = PawSurfaceDark,
    onSurface = PawOnSurfaceDark,
    surfaceVariant = PawSurfaceVariantDark,
    onSurfaceVariant = PawOnSurfaceVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = PawAmberPrimaryLight,
    onPrimary = PawAmberOnPrimaryLight,
    primaryContainer = PawAmberContainerLight,
    onPrimaryContainer = PawAmberOnContainerLight,
    secondary = PawSageSecondaryLight,
    onSecondary = PawSageOnSecondaryLight,
    secondaryContainer = PawSageContainerLight,
    onSecondaryContainer = PawSageOnContainerLight,
    tertiary = PawTealTertiaryLight,
    onTertiary = PawTealOnTertiaryLight,
    tertiaryContainer = PawTealContainerLight,
    onTertiaryContainer = PawTealOnContainerLight,
    background = PawBgLight,
    onBackground = PawOnSurfaceLight,
    surface = PawSurfaceLight,
    onSurface = PawOnSurfaceLight,
    surfaceVariant = PawSurfaceVariantLight,
    onSurfaceVariant = PawOnSurfaceVariantLight
)

@Composable
fun PawLensTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
