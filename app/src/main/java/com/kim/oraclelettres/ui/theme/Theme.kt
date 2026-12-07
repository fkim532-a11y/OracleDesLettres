package com.kim.oraclelettres.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

// Un seul thème : la nuit étoilée, quel que soit le réglage du téléphone
private val NightColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = NightEdge,
    secondary = Ivory,
    onSecondary = NightEdge,
    background = NightEdge,
    onBackground = IvoryLight,
    surface = NightMiddle,
    onSurface = IvoryLight,
    surfaceVariant = NightCenter,
    onSurfaceVariant = Ivory,
    outline = Gold.copy(alpha = 0.4f),
    scrim = Color.Black,
)

/** Hauteur d'écran de référence (le téléphone de François, 853 dp) et taille de texte minimale à cette hauteur. */
private const val REF_HEIGHT_DP = 853f
private const val MIN_TEXT_SCALE = 1.25f

@Composable
fun OracleLettresTheme(content: @Composable () -> Unit) {
    // Taille de texte minimale selon la hauteur de l'écran (19/11 : à 100 %, le texte était trop petit).
    // Le réglage du téléphone l'emporte s'il est plus grand. Les tailles fixées en dp ne changent pas.
    val density = LocalDensity.current
    val minScale = LocalConfiguration.current.screenHeightDp / REF_HEIGHT_DP * MIN_TEXT_SCALE
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, maxOf(density.fontScale, minScale))
    ) {
        MaterialTheme(
            colorScheme = NightColorScheme,
            typography = Typography,
            content = content
        )
    }
}
