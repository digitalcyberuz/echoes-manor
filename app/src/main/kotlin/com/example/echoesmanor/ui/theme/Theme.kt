package com.example.echoesmanor.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ManorLightColorScheme = lightColorScheme(
  primary = primaryLight,
  onPrimary = IvorySurface,
  primaryContainer = primaryContainerLight,
  onPrimaryContainer = InkDark,
  secondary = secondaryLight,
  onSecondary = InkDark,
  secondaryContainer = AmberContainer,
  tertiary = tertiaryLight,
  background = CreamBackground,
  onBackground = InkDark,
  surface = IvorySurface,
  onSurface = InkDark,
  surfaceVariant = SandSurface,
  onSurfaceVariant = InkMuted,
)

@Composable
fun EchoesManorTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = ManorLightColorScheme,
    typography = Typography,
    content = content,
  )
}
