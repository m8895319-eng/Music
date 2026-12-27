package com.nextmusic.app.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.nextmusic.app.domain.model.ThemeMode

/** A restrained graphite palette with one warm, high-contrast accent. */
val NmBackground = Color(0xFF08090B)
val NmSurface = Color(0xFF111316)
val NmSurfaceVariant = Color(0xFF191C20)
val NmPrimary = Color(0xFFC7F464)
val NmPrimaryVariant = Color(0xFFE2FFA6)
val NmAccent = Color(0xFF9DE7E0)
val NmPink = Color(0xFFC4B5FD)
val NmOnBackground = Color(0xFFF4F5F2)
val NmOnSurface = Color(0xFFE7E9E4)
val NmOnSurfaceVariant = Color(0xFF9AA09A)

private val DarkScheme = darkColorScheme(
    primary = NmPrimary,
    onPrimary = Color(0xFF11150A),
    primaryContainer = Color(0xFF2B3518),
    onPrimaryContainer = NmPrimaryVariant,
    secondary = NmAccent,
    onSecondary = Color(0xFF102321),
    tertiary = NmPink,
    background = NmBackground,
    onBackground = NmOnBackground,
    surface = NmSurface,
    onSurface = NmOnSurface,
    surfaceVariant = NmSurfaceVariant,
    onSurfaceVariant = NmOnSurfaceVariant,
    surfaceContainer = NmSurface,
    surfaceContainerHigh = NmSurfaceVariant,
    outline = Color(0xFF3A403B),
    outlineVariant = Color(0xFF282D29),
    error = Color(0xFFFFB4AB),
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF415B12),
    onPrimary = Color.White,
    secondary = Color(0xFF176B66),
    tertiary = Color(0xFF6D4AA2),
    background = Color(0xFFF7F8F5),
    onBackground = Color(0xFF171A17),
    surface = Color.White,
    onSurface = Color(0xFF252925),
    surfaceVariant = Color(0xFFEEF0EB),
    onSurfaceVariant = Color(0xFF5D655E),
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
