package com.example.chatbothealthcare.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.chatbothealthcare.data.AppTheme

private val NovaPurpleColorScheme = lightColorScheme(
    primary = NovaPurplePrimary,
    onPrimary = Color.White,
    primaryContainer = NovaPurpleContainer,
    onPrimaryContainer = NovaOnPurpleContainer,
    secondary = NovaPurpleSecondary,
    onSecondary = Color.White,
    tertiary = NovaPurpleTertiary,
    background = SurfaceLight,
    surface = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

private val DarkColorScheme = darkColorScheme(
    primary = NovaPurpleSecondary,
    onPrimary = Color.White,
    secondary = NovaPurpleTertiary,
    tertiary = Pink80,
    background = Color(0xFF1C1B1F),
    surface = Color(0xFF1C1B1F),
)

private val LightColorScheme = lightColorScheme(
    primary = NovaPurplePrimary,
    secondary = NovaPurpleSecondary,
    tertiary = Pink40,
    background = SurfaceLight,
    surface = Color.White
)

private val AmoledColorScheme = darkColorScheme(
    primary = Color.White,
    secondary = Color.Gray,
    background = AmoledBackground,
    surface = AmoledSurface,
    onBackground = Color.White,
    onSurface = Color.White
)

private val BlueColorScheme = lightColorScheme(
    primary = BluePrimary,
    secondary = BlueSecondary,
    tertiary = BlueTertiary,
    background = Color(0xFFF0F7FF)
)

private val GreenColorScheme = lightColorScheme(
    primary = GreenPrimary,
    secondary = GreenSecondary,
    tertiary = GreenTertiary,
    background = Color(0xFFF1F8E9)
)

@Composable
fun ChatBotHealthcareTheme(
    appTheme: AppTheme = AppTheme.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (appTheme) {
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
        AppTheme.AMOLED -> true
        AppTheme.BLUE -> false
        AppTheme.GREEN -> false
        AppTheme.PURPLE -> false
        AppTheme.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when (appTheme) {
        AppTheme.LIGHT -> LightColorScheme
        AppTheme.DARK -> DarkColorScheme
        AppTheme.AMOLED -> AmoledColorScheme
        AppTheme.BLUE -> BlueColorScheme
        AppTheme.GREEN -> GreenColorScheme
        AppTheme.PURPLE -> NovaPurpleColorScheme
        AppTheme.SYSTEM -> {
            if (isSystemInDarkTheme()) DarkColorScheme else LightColorScheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
