package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.example.data.preferences.AppTheme

// 1. DEFAULT (Base: Maroon/Red Heritage, Accent: Light Blue / Soft Blue - Light)
private val DefaultColorScheme = lightColorScheme(
    primary = DefaultPrimary,
    onPrimary = DefaultOnPrimary,
    primaryContainer = DefaultPrimaryContainer,
    onPrimaryContainer = DefaultOnPrimaryContainer,
    secondary = DefaultSecondary,
    onSecondary = DefaultOnSecondary,
    secondaryContainer = DefaultSecondaryContainer,
    onSecondaryContainer = DefaultOnSecondaryContainer,
    tertiary = DefaultTertiary,
    onTertiary = DefaultOnTertiary,
    tertiaryContainer = DefaultTertiaryContainer,
    onTertiaryContainer = DefaultOnTertiaryContainer,
    background = DefaultBackground,
    onBackground = DefaultOnBackground,
    surface = DefaultSurface,
    onSurface = DefaultOnSurface,
    surfaceVariant = DefaultSurfaceVariant,
    onSurfaceVariant = DefaultOnSurfaceVariant,
    outline = DefaultOutline,
    outlineVariant = DefaultOutlineVariant
)

// 2. DARK BLUE (Base: Deep Midnight Navy, Accent: Light Blue / Soft Cyan - Dark)
private val DarkBlueColorScheme = darkColorScheme(
    primary = DarkBluePrimary,
    onPrimary = DarkBlueOnPrimary,
    primaryContainer = DarkBluePrimaryContainer,
    onPrimaryContainer = DarkBlueOnPrimaryContainer,
    secondary = DarkBlueSecondary,
    onSecondary = DarkBlueOnSecondary,
    secondaryContainer = DarkBlueSecondaryContainer,
    onSecondaryContainer = DarkBlueOnSecondaryContainer,
    tertiary = DarkBlueTertiary,
    onTertiary = DarkBlueOnTertiary,
    tertiaryContainer = DarkBlueTertiaryContainer,
    onTertiaryContainer = DarkBlueOnTertiaryContainer,
    background = DarkBlueBackground,
    onBackground = DarkBlueOnBackground,
    surface = DarkBlueSurface,
    onSurface = DarkBlueOnSurface,
    surfaceVariant = DarkBlueSurfaceVariant,
    onSurfaceVariant = DarkBlueOnSurfaceVariant,
    outline = DarkBlueOutline,
    outlineVariant = DarkBlueOutlineVariant
)

// 3. EMERALD DARK (Base: Deep Forest Emerald, Accent: Soft Emerald / Mint - Dark)
private val EmeraldDarkColorScheme = darkColorScheme(
    primary = EmeraldDarkPrimary,
    onPrimary = EmeraldDarkOnPrimary,
    primaryContainer = EmeraldDarkPrimaryContainer,
    onPrimaryContainer = EmeraldDarkOnPrimaryContainer,
    secondary = EmeraldDarkSecondary,
    onSecondary = EmeraldDarkOnSecondary,
    secondaryContainer = EmeraldDarkSecondaryContainer,
    onSecondaryContainer = EmeraldDarkOnSecondaryContainer,
    tertiary = EmeraldDarkTertiary,
    onTertiary = EmeraldDarkOnTertiary,
    tertiaryContainer = EmeraldDarkTertiaryContainer,
    onTertiaryContainer = EmeraldDarkOnTertiaryContainer,
    background = EmeraldDarkBackground,
    onBackground = EmeraldDarkOnBackground,
    surface = EmeraldDarkSurface,
    onSurface = EmeraldDarkOnSurface,
    surfaceVariant = EmeraldDarkSurfaceVariant,
    onSurfaceVariant = EmeraldDarkOnSurfaceVariant,
    outline = EmeraldDarkOutline,
    outlineVariant = EmeraldDarkOutlineVariant
)

// 4. BLUE (Base: Royal Sapphire Blue, Accent: Light Blue / Azure - Light)
private val BlueColorScheme = lightColorScheme(
    primary = BluePrimary,
    onPrimary = BlueOnPrimary,
    primaryContainer = BluePrimaryContainer,
    onPrimaryContainer = BlueOnPrimaryContainer,
    secondary = BlueSecondary,
    onSecondary = BlueOnSecondary,
    secondaryContainer = BlueSecondaryContainer,
    onSecondaryContainer = BlueOnSecondaryContainer,
    tertiary = BlueTertiary,
    onTertiary = BlueOnTertiary,
    tertiaryContainer = BlueTertiaryContainer,
    onTertiaryContainer = BlueOnTertiaryContainer,
    background = BlueBackground,
    onBackground = BlueOnBackground,
    surface = BlueSurface,
    onSurface = BlueOnSurface,
    surfaceVariant = BlueSurfaceVariant,
    onSurfaceVariant = BlueOnSurfaceVariant,
    outline = BlueOutline,
    outlineVariant = BlueOutlineVariant
)

fun getAppColorScheme(appTheme: AppTheme): ColorScheme {
    return when (appTheme) {
        AppTheme.DEFAULT -> DefaultColorScheme
        AppTheme.DARK_BLUE -> DarkBlueColorScheme
        AppTheme.EMERALD_DARK -> EmeraldDarkColorScheme
        AppTheme.BLUE -> BlueColorScheme
    }
}

fun isThemeDark(appTheme: AppTheme): Boolean {
    return appTheme == AppTheme.DARK_BLUE || appTheme == AppTheme.EMERALD_DARK
}

@Composable
fun QuranKareemTheme(
    appTheme: AppTheme = AppTheme.DEFAULT,
    content: @Composable () -> Unit
) {
    val colorScheme = getAppColorScheme(appTheme)
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
