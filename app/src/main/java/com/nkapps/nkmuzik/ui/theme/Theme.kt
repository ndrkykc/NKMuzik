package com.nkapps.nkmuzik.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowInsetsControllerCompat

enum class ThemeMode {
    SYSTEM, LIGHT, NIGHT_BLUE, DARK
}

// Karanlık Tema (Siyah / OLED — Nötr Monokrom)
private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFF3F4F6),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF2A2A2A),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFD1D5DB),
    onSecondary = Color.Black,
    background = PureBlackBackground,
    onBackground = Color.White,
    surface = PureBlackBackground,
    surfaceVariant = PureBlackSurface,
    surfaceTint = Color.Transparent,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFC4C7C5),
    surfaceContainer = PureBlackSurface,
    surfaceContainerHigh = PureBlackCardSurface,
    surfaceContainerLow = PureBlackContainer,
    secondaryContainer = PureBlackCardSurface,
    onSecondaryContainer = Color.White
)

// Gece Mavisi Tema (Derin Lacivert — Nötr Soğuk Beyaz Vurgu)
private val NightBlueColorScheme = darkColorScheme(
    primary = Color(0xFFF1F5F9),
    onPrimary = DeepNightBlue,
    primaryContainer = Color(0xFF23304D),
    onPrimaryContainer = Color(0xFFF8FAFC),
    secondary = Color(0xFFCBD5E1),
    onSecondary = DeepNightBlue,
    background = DeepNightBlue,
    onBackground = TextPrimary,
    surface = DeepNightBlue,
    surfaceVariant = DeepNightBlue,
    surfaceTint = Color.Transparent,
    onSurface = TextPrimary,
    onSurfaceVariant = Color(0xFFC4C7C5),
    surfaceContainer = DarkSlateSurface,
    surfaceContainerHigh = CardSurface,
    surfaceContainerLow = CardSurface,
    secondaryContainer = CardSurface,
    onSecondaryContainer = TextPrimary
)

// Açık Tema (Nötr Antrasit / Siyah Vurgu)
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5E7EB),
    onPrimaryContainer = Color(0xFF111827),
    secondary = Color(0xFF4B5563),
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    surfaceVariant = LightSurface,
    surfaceTint = Color.Transparent,
    onSurface = LightTextPrimary,
    surfaceContainer = LightCardSurface,
    surfaceContainerHigh = LightCardSurface,
    surfaceContainerLow = LightSurface,
    secondaryContainer = LightCardSurface,
    onSecondaryContainer = LightTextPrimary
)

@Composable
fun NKMüzikTheme(
    themeMode: ThemeMode = ThemeMode.NIGHT_BLUE,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.NIGHT_BLUE -> true
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowInsetsControllerCompat(window, window.decorView)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        themeMode == ThemeMode.NIGHT_BLUE -> NightBlueColorScheme
        themeMode == ThemeMode.DARK -> DarkColorScheme
        themeMode == ThemeMode.LIGHT -> LightColorScheme
        else -> if (darkTheme) DarkColorScheme else LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            content()
        }
    }
}
