package io.github.hesamsharifi910.logs.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.hesamsharifi910.logs.data.AppLanguage

private val LogsDarkColorScheme = darkColorScheme(
  primary = VioletCore,
  onPrimary = ObsidianVoid,
  primaryContainer = VioletSurface,
  onPrimaryContainer = TextPrimary,
  secondary = EmeraldCore,
  onSecondary = ObsidianVoid,
  secondaryContainer = EmeraldSurface,
  onSecondaryContainer = TextPrimary,
  tertiary = StatusCyan,
  background = ObsidianVoid,
  onBackground = TextPrimary,
  surface = GraphiteSurface,
  onSurface = TextPrimary,
  surfaceVariant = GraphiteElevated,
  onSurfaceVariant = TextSecondary,
  outline = HairlineBorder,
  error = StatusDanger,
  onError = TextPrimary
)

private val LogsShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LogsTheme(
  language: AppLanguage = AppLanguage.EN,
  content: @Composable () -> Unit
) {
  val isPersian = language == AppLanguage.FA
  val layoutDirection = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

  CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
    MaterialTheme(
      colorScheme = LogsDarkColorScheme,
      typography = buildLogsTypography(isPersian),
      shapes = LogsShapes,
      content = content
    )
  }
}
