package com.agamy.storeops.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealDark,
    secondary = AmberAccent,
    onSecondary = Color(0xFF3A2600),
    secondaryContainer = AmberContainer,
    onSecondaryContainer = Color(0xFF5C3D00),
    background = AppBackground,
    onBackground = AppText,
    surface = AppSurface,
    onSurface = AppText,
    onSurfaceVariant = AppMutedText,
    error = AppError,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = Color(0xFF00332E),
    primaryContainer = TealContainerDark,
    onPrimaryContainer = Color(0xFFD7ECE8),
    secondary = AmberAccentDark,
    onSecondary = Color(0xFF3A2600),
    background = AppBackgroundDark,
    onBackground = AppTextDark,
    surface = AppSurfaceDark,
    onSurface = AppTextDark,
    onSurfaceVariant = AppMutedTextDark,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun StoreOpsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )

}