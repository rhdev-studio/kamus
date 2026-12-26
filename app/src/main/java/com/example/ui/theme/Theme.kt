package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.prefs.ThemeMode

@Immutable
data class KamusSemanticColors(
    val synonymBg: Color,
    val synonymFg: Color,
    val synonymBorder: Color,
    val antonymBg: Color,
    val antonymFg: Color,
    val antonymBorder: Color,
    val idBadgeBg: Color,
    val idBadgeFg: Color,
    val enBadgeBg: Color,
    val enBadgeFg: Color,
    val redirectBg: Color,
    val redirectFg: Color,
    val redirectBorder: Color,
    val bookmarkActive: Color,
    val verbStripBg: Color,
    val verbStripBorder: Color,
    val listenEnBg: Color,
    val listenEnFg: Color,
    val listenIdBg: Color,
    val listenIdFg: Color,
)

private val LightSemanticColors = KamusSemanticColors(
    synonymBg = Color(0xFFE9F1FF),
    synonymFg = Color(0xFF1543B0),
    synonymBorder = Color(0xFFC2D5FB),
    antonymBg = Color(0xFFFDF0F2),
    antonymFg = Color(0xFFB52536),
    antonymBorder = Color(0xFFF3C6CD),
    idBadgeBg = Color(0xFFFDECEF),
    idBadgeFg = Color(0xFFB91C2C),
    enBadgeBg = Color(0xFFE6EEFF),
    enBadgeFg = Color(0xFF1A4BC2),
    redirectBg = Color(0xFFFFF6E0),
    redirectFg = Color(0xFF7B4E00),
    redirectBorder = Color(0xFFF4D38B),
    bookmarkActive = Color(0xFFC93545),
    verbStripBg = Color(0xFFF0F4FC),
    verbStripBorder = Color(0xFFD6E1F5),
    listenEnBg = Color(0xFFE6EEFF),
    listenEnFg = Color(0xFF1F4B99),
    listenIdBg = Color(0xFFFBECEE),
    listenIdFg = Color(0xFFA63442),
)

private val DarkSemanticColors = KamusSemanticColors(
    synonymBg = Color(0xFF162B54),
    synonymFg = Color(0xFF9EC0FF),
    synonymBorder = Color(0xFF284785),
    antonymBg = Color(0xFF3E1820),
    antonymFg = Color(0xFFFF9CA7),
    antonymBorder = Color(0xFF692B38),
    idBadgeBg = Color(0xFF471922),
    idBadgeFg = Color(0xFFFF9CA7),
    enBadgeBg = Color(0xFF162B54),
    enBadgeFg = Color(0xFF9EC0FF),
    redirectBg = Color(0xFF33260C),
    redirectFg = Color(0xFFF8D077),
    redirectBorder = Color(0xFF634A17),
    bookmarkActive = Color(0xFFFF6B7A),
    verbStripBg = Color(0xFF16223A),
    verbStripBorder = Color(0xFF27395E),
    listenEnBg = Color(0xFF1B2E52),
    listenEnFg = Color(0xFFA6C4F7),
    listenIdBg = Color(0xFF3E1E26),
    listenIdFg = Color(0xFFF4A8B2),
)

val LocalKamusColors = staticCompositionLocalOf { LightSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = SkyCobaltPrimary,
    onPrimary = SkyCobaltOnPrimary,
    primaryContainer = SkyCobaltPrimaryContainer,
    onPrimaryContainer = SkyCobaltOnPrimaryContainer,
    secondary = GoldSecondary,
    onSecondary = GoldOnSecondary,
    secondaryContainer = GoldSecondaryContainer,
    onSecondaryContainer = GoldOnSecondaryContainer,
    tertiary = RoseTertiary,
    onTertiary = RoseOnTertiary,
    tertiaryContainer = RoseTertiaryContainer,
    onTertiaryContainer = RoseOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = CobaltOnPrimary,
    primaryContainer = CobaltPrimaryContainer,
    onPrimaryContainer = CobaltOnPrimaryContainer,
    secondary = AmberSecondary,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberSecondaryContainer,
    onSecondaryContainer = AmberOnSecondaryContainer,
    tertiary = CrimsonTertiary,
    onTertiary = CrimsonOnTertiary,
    tertiaryContainer = CrimsonTertiaryContainer,
    onTertiaryContainer = CrimsonOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
)

private val KamusShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KamusTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalKamusColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = KamusShapes,
            content = content,
        )
    }
}
