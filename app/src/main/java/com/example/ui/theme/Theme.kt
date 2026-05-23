package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
  primary = NewsNowPrimary,
  onPrimary = Color.White,
  primaryContainer = NewsNowPrimaryDark,
  secondary = NewsNowAccent,
  background = DarkBackground,
  surface = DarkSurface,
  surfaceVariant = DarkSurfaceVariant,
  onBackground = DarkOnBackground,
  onSurface = DarkOnSurface,
  onSurfaceVariant = DarkOnSurface
)

private val LightColorScheme = lightColorScheme(
  primary = NewsNowPrimary,
  onPrimary = Color.White,
  primaryContainer = NewsNowAccent,
  secondary = NewsNowPrimaryDark,
  background = LightBackground,
  surface = LightSurface,
  surfaceVariant = LightSurfaceVariant,
  onBackground = LightOnBackground,
  onSurface = LightOnSurface,
  onSurfaceVariant = LightOnSurface
)

@Composable
fun NewsNowTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Disabling dynamic colors by default keeps the exact coral brand identity (user requests visual consistency)
  dynamicColor: Boolean = false,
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

