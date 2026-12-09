package dev.uzair.myscom.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import dev.uzair.myscom.settings.ThemeMode

private val LightColors = lightColorScheme(
    primary = Green700,
    onPrimary = Snow,
    primaryContainer = Green100,
    onPrimaryContainer = Green900,
    secondary = Teal700,
    onSecondary = Snow,
    secondaryContainer = Teal100,
    onSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF001F26),
    tertiary = Gold700,
    onTertiary = Snow,
    tertiaryContainer = Gold100,
    onTertiaryContainer = androidx.compose.ui.graphics.Color(0xFF2B1700),
    background = Snow,
    onBackground = Ink,
    surface = Snow,
    onSurface = Ink,
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFFDBE5DF),
    onSurfaceVariant = InkMuted,
    outline = androidx.compose.ui.graphics.Color(0xFF707974),
    error = androidx.compose.ui.graphics.Color(0xFFB3261E),
    onError = Snow,
)

private val DarkColors = darkColorScheme(
    primary = Green300,
    onPrimary = androidx.compose.ui.graphics.Color(0xFF003827),
    primaryContainer = androidx.compose.ui.graphics.Color(0xFF00513A),
    onPrimaryContainer = Green100,
    secondary = Teal300,
    onSecondary = androidx.compose.ui.graphics.Color(0xFF003640),
    secondaryContainer = androidx.compose.ui.graphics.Color(0xFF004E5C),
    onSecondaryContainer = Teal100,
    tertiary = Gold300,
    onTertiary = androidx.compose.ui.graphics.Color(0xFF482900),
    tertiaryContainer = androidx.compose.ui.graphics.Color(0xFF684000),
    onTertiaryContainer = Gold100,
    background = Night,
    onBackground = androidx.compose.ui.graphics.Color(0xFFE1E3DF),
    surface = Night,
    onSurface = androidx.compose.ui.graphics.Color(0xFFE1E3DF),
    surfaceVariant = androidx.compose.ui.graphics.Color(0xFF404944),
    onSurfaceVariant = NightMuted,
    outline = androidx.compose.ui.graphics.Color(0xFF89938D),
    error = androidx.compose.ui.graphics.Color(0xFFF2B8B5),
    onError = androidx.compose.ui.graphics.Color(0xFF601410),
)

@Composable
fun MyScomTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
