package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = DarkBg,
    surface = CardSlate,
    onBackground = TextWhite,
    onSurface = TextWhite
  )

private val LightColorScheme =
  darkColorScheme( // We prefer a cohesive dark/neon experience as standard, as it provides a premium digital atmosphere
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80,
    background = DarkBg,
    surface = CardSlate,
    onBackground = TextWhite,
    onSurface = TextWhite
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force modern technical dark theme
  dynamicColor: Boolean = false, // Use our custom color tokens for brand identity
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else DarkColorScheme


  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
