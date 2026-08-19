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
    primary = BioNeonGreenPrimary,
    onPrimary = BioNeonGreenOn,
    primaryContainer = BioDarkSurfaceElevated,
    onPrimaryContainer = BioNeonGreenPrimary,
    secondary = BioDnaGreen,
    onSecondary = DarkBackground,
    secondaryContainer = BioDarkSurfaceElevated,
    onSecondaryContainer = DarkOnSurface,
    tertiary = BioCyanAccent,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = BioMutedText,
    outline = DarkOutline,
    outlineVariant = BioDarkBorderHighlight
  )

private val LightColorScheme = DarkColorScheme // Default to Sophisticated Dark throughout

@Composable
fun BioGenomixTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false, // Set false to prioritize brand biotechnology palette
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

