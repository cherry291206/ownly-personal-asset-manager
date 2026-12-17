package com.ownly.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OwnlyLightScheme = lightColorScheme(
    primary = RoyalNavy,
    onPrimary = PureWhite,
    primaryContainer = DeepBlue,
    onPrimaryContainer = Ivory,
    secondary = AntiqueGold,
    onSecondary = RoyalNavy,
    secondaryContainer = SoftGoldSurface,
    onSecondaryContainer = RoyalNavy,
    tertiary = MutedEmerald,
    onTertiary = PureWhite,
    background = Ivory,
    onBackground = RoyalNavy,
    surface = PureWhite,
    onSurface = RoyalNavy,
    surfaceVariant = SoftGoldSurface,
    onSurfaceVariant = Slate,
    outline = SoftSlateBorder,
    error = CrimsonAlert,
    onError = PureWhite
)

private val OwnlyDarkScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = RoyalNavy,
    primaryContainer = DeepBlue,
    onPrimaryContainer = Ivory,
    secondary = MutedEmerald,
    onSecondary = PureWhite,
    secondaryContainer = SoftNavySurface,
    onSecondaryContainer = Ivory,
    tertiary = AntiqueGold,
    onTertiary = RoyalNavy,
    background = RoyalNavy,
    onBackground = Ivory,
    surface = DeepBlue,
    onSurface = Ivory,
    surfaceVariant = SoftNavySurface,
    onSurfaceVariant = Slate,
    outline = DarkBorder,
    error = CrimsonAlert,
    onError = PureWhite
)

private val OwnlyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun OwnlyTheme(
    themePreference: String = "SYSTEM",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference.uppercase()) {
        "DARK" -> true
        "LIGHT" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (darkTheme) OwnlyDarkScheme else OwnlyLightScheme,
        typography = OwnlyTypography,
        shapes = OwnlyShapes,
        content = content
    )
}
