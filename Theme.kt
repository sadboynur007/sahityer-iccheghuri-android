package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val PremiumWhiteLiteraryColorScheme = lightColorScheme(
    primary = OfficialColorSkyBlue,
    onPrimary = OfficialColorPureWhite,
    primaryContainer = OfficialColorPureWhite,
    onPrimaryContainer = OfficialColorBlack,
    inversePrimary = OfficialColorSkyBlue,
    secondary = OfficialColorPurple,
    onSecondary = OfficialColorPureWhite,
    secondaryContainer = OfficialColorPureWhite,
    onSecondaryContainer = OfficialColorBlack,
    tertiary = OfficialColorGolden,
    onTertiary = OfficialColorPureWhite,
    tertiaryContainer = OfficialColorPureWhite,
    onTertiaryContainer = OfficialColorBlack,
    background = OfficialColorPureWhite,
    onBackground = OfficialColorBlack,
    surface = OfficialColorPureWhite,
    onSurface = OfficialColorBlack,
    surfaceVariant = OfficialColorPureWhite,
    onSurfaceVariant = PremiumSecondaryText,
    surfaceTint = Color.Transparent,
    inverseSurface = OfficialColorBlack,
    inverseOnSurface = OfficialColorPureWhite,
    error = OfficialColorRed,
    onError = OfficialColorPureWhite,
    errorContainer = OfficialColorPureWhite,
    onErrorContainer = OfficialColorRed,
    outline = PremiumCardBorder,
    outlineVariant = PremiumCardBorder,
    scrim = Color(0x66000000),
    surfaceBright = OfficialColorPureWhite,
    surfaceDim = OfficialColorPureWhite,
    surfaceContainerLowest = OfficialColorPureWhite,
    surfaceContainerLow = OfficialColorPureWhite,
    surfaceContainer = OfficialColorPureWhite,
    surfaceContainerHigh = OfficialColorPureWhite,
    surfaceContainerHighest = OfficialColorPureWhite
)

@Composable
fun SahityerIchheghuriTheme(
    darkTheme: Boolean = false,
    bengaliFont: BengaliFont = BengaliFont.DEFAULT,
    content: @Composable () -> Unit
) {
    val colorScheme = PremiumWhiteLiteraryColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val context = view.context
            if (context is Activity) {
                val window = context.window
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = true
                    isAppearanceLightNavigationBars = true
                }
            }
        }
    }

    val dynamicTypography = getBengaliTypography(bengaliFont)

    CompositionLocalProvider(
        LocalBengaliFont provides bengaliFont
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = dynamicTypography
        ) {
            ProvideTextStyle(
                value = dynamicTypography.bodyMedium.copy(color = OfficialColorBlack),
                content = content
            )
        }
    }
}
