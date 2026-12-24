package com.nextmusic.app.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.nextmusic.app.domain.model.ThemeMode

// NEXT MUSIC palette: black / graphite / deep violet with bright accents.
val NmBackground = Color(0xFF0B0B10)
val NmSurface = Color(0xFF16161E)
val NmSurfaceVariant = Color(0xFF1E1E28)
val NmPrimary = Color(0xFF8B5CF6)
val NmPrimaryVariant = Color(0xFFA78BFA)
val NmAccent = Color(0xFF22D3EE)
val NmPink = Color(0xFFEC4899)
val NmOnBackground = Color(0xFFF4F4F5)
val NmOnSurface = Color(0xFFE4E4E7)
val NmOnSurfaceVariant = Color(0xFFA1A1AA)

private val DarkScheme = darkColorScheme(
    primary = NmPrimary,
    onPrimary = Color.White,
    secondary = NmAccent,
    tertiary = NmPink,
    background = NmBackground,
    onBackground = NmOnBackground,
    surface = NmSurface,
    onSurface = NmOnSurface,
    surfaceVariant = NmSurfaceVariant,
    onSurfaceVariant = NmOnSurfaceVariant,
    surfaceContainer = NmSurface,
    surfaceContainerHigh = NmSurfaceVariant,
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color.White,
    secondary = Color(0xFF0891B2),
    tertiary = Color(0xFFDB2777),
    background = Color(0xFFFAFAFC),
    onBackground = Color(0xFF18181B),
    surface = Color.White,
    onSurface = Color(0xFF27272A),
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = Color(0xFF52525B),
)

@Composable
fun NextMusicTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        typography = NextMusicTypography,
        content = content,
    )
}
