package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StudioLightColorScheme = lightColorScheme(
  primary = CobaltPrimary,
  onPrimary = Color.White,
  primaryContainer = CobaltContainer,
  onPrimaryContainer = CobaltDark,
  secondary = TerracottaSecondary,
  onSecondary = Color.White,
  secondaryContainer = TerracottaContainer,
  onSecondaryContainer = TerracottaDark,
  tertiary = SageTertiary,
  onTertiary = Color.White,
  tertiaryContainer = SageContainer,
  background = DraftingPaper,
  onBackground = InkPrimary,
  surface = CardWhite,
  onSurface = InkPrimary,
  surfaceVariant = StudioTray,
  onSurfaceVariant = InkSecondary,
  outline = HairlineStone,
  error = ErrorCrimson,
)

private val StudioShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
)

@Composable
fun ArchiStudioTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = StudioLightColorScheme,
    typography = Typography,
    shapes = StudioShapes,
    content = content,
  )
}
