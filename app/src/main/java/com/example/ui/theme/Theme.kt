package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Immutable
data class PawSemanticColors(
    val statusDangerContainer: Color,
    val statusOnDangerContainer: Color,
    val statusDangerBar: Color,
    val statusWarningContainer: Color,
    val statusOnWarningContainer: Color,
    val statusWarningBar: Color,
    val statusSafeContainer: Color,
    val statusOnSafeContainer: Color,
    val statusSafeBar: Color,
    val supportCardBg: Color,
    val supportTitle: Color,
    val supportBody: Color,
    val supportMeta: Color,
    val supportAccent: Color,
    val supportOnAccent: Color
)

private val LightPawSemanticColors = PawSemanticColors(
    statusDangerContainer = PawStatusDangerContainerLight,
    statusOnDangerContainer = PawStatusOnDangerContainerLight,
    statusDangerBar = PawStatusDangerBarLight,
    statusWarningContainer = PawStatusWarningContainerLight,
    statusOnWarningContainer = PawStatusOnWarningContainerLight,
    statusWarningBar = PawStatusWarningBarLight,
    statusSafeContainer = PawStatusSafeContainerLight,
    statusOnSafeContainer = PawStatusOnSafeContainerLight,
    statusSafeBar = PawStatusSafeBarLight,
    supportCardBg = PawSupportCardBgLight,
    supportTitle = PawSupportTitleLight,
    supportBody = PawSupportBodyLight,
    supportMeta = PawSupportMetaLight,
    supportAccent = PawSupportAccentYellow,
    supportOnAccent = PawSupportOnAccentDarkBrown
)

private val DarkPawSemanticColors = PawSemanticColors(
    statusDangerContainer = PawStatusDangerContainerDark,
    statusOnDangerContainer = PawStatusOnDangerContainerDark,
    statusDangerBar = PawStatusDangerBarDark,
    statusWarningContainer = PawStatusWarningContainerDark,
    statusOnWarningContainer = PawStatusOnWarningContainerDark,
    statusWarningBar = PawStatusWarningBarDark,
    statusSafeContainer = PawStatusSafeContainerDark,
    statusOnSafeContainer = PawStatusOnSafeContainerDark,
    statusSafeBar = PawStatusSafeBarDark,
    supportCardBg = PawSurfaceVariantDark,
    supportTitle = PawOnSurfaceDark,
    supportBody = PawOnSurfaceVariantDark,
    supportMeta = PawOnSurfaceVariantDark,
    supportAccent = PawSupportAccentYellow,
    supportOnAccent = PawSupportOnAccentDarkBrown
)

private val DarkColorScheme = darkColorScheme(
    primary = PawPinePrimaryDark,
    onPrimary = PawPineOnPrimaryDark,
    primaryContainer = PawPineContainerDark,
    onPrimaryContainer = PawPineOnContainerDark,
    secondary = PawClaySecondaryDark,
    onSecondary = PawClayOnSecondaryDark,
    secondaryContainer = PawClayContainerDark,
    onSecondaryContainer = PawClayOnContainerDark,
    tertiary = PawPassportTertiaryDark,
    onTertiary = PawPassportOnTertiaryDark,
    tertiaryContainer = PawPassportContainerDark,
    onTertiaryContainer = PawPassportOnContainerDark,
    background = PawBgDark,
    onBackground = PawOnSurfaceDark,
    surface = PawSurfaceDark,
    onSurface = PawOnSurfaceDark,
    surfaceVariant = PawSurfaceVariantDark,
    onSurfaceVariant = PawOnSurfaceVariantDark,
    outlineVariant = PawOutlineVariantDark,
    outline = PawOnSurfaceVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = PawPinePrimaryLight,
    onPrimary = PawPineOnPrimaryLight,
    primaryContainer = PawPineContainerLight,
    onPrimaryContainer = PawPineOnContainerLight,
    secondary = PawClaySecondaryLight,
    onSecondary = PawClayOnSecondaryLight,
    secondaryContainer = PawClayContainerLight,
    onSecondaryContainer = PawClayOnContainerLight,
    tertiary = PawPassportTertiaryLight,
    onTertiary = PawPassportOnTertiaryLight,
    tertiaryContainer = PawPassportContainerLight,
    onTertiaryContainer = PawPassportOnContainerLight,
    background = PawBgLight,
    onBackground = PawOnSurfaceLight,
    surface = PawSurfaceLight,
    onSurface = PawOnSurfaceLight,
    surfaceVariant = PawSurfaceVariantLight,
    onSurfaceVariant = PawOnSurfaceVariantLight,
    outlineVariant = PawOutlineVariantLight,
    outline = PawOnSurfaceVariantLight
)

val PawShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val LocalPawLensDarkTheme = staticCompositionLocalOf { false }
val LocalPawSemanticColors = staticCompositionLocalOf { LightPawSemanticColors }

@Composable
fun PawLensTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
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
    val semanticColors = if (darkTheme) DarkPawSemanticColors else LightPawSemanticColors

    androidx.compose.runtime.CompositionLocalProvider(
        LocalPawLensDarkTheme provides darkTheme,
        LocalPawSemanticColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = PawShapes,
            content = content
        )
    }
}
