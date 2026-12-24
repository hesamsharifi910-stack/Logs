package io.github.hesamsharifi910.logs.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.hesamsharifi910.logs.R

val SpaceGroteskFontFamily = FontFamily(
  Font(R.font.space_grotesk, FontWeight.Normal),
  Font(R.font.space_grotesk, FontWeight.Medium),
  Font(R.font.space_grotesk, FontWeight.SemiBold),
  Font(R.font.space_grotesk, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
  Font(R.font.jetbrains_mono, FontWeight.SemiBold)
)

val VazirmatnFontFamily = FontFamily(
  Font(R.font.vazirmatn, FontWeight.Normal),
  Font(R.font.vazirmatn, FontWeight.Medium),
  Font(R.font.vazirmatn, FontWeight.SemiBold),
  Font(R.font.vazirmatn, FontWeight.Bold)
)

fun buildLogsTypography(isPersian: Boolean): Typography {
  val primary = if (isPersian) VazirmatnFontFamily else SpaceGroteskFontFamily
  return Typography(
    displaySmall = TextStyle(
      fontFamily = primary,
      fontWeight = FontWeight.Bold,
      fontSize = 32.sp,
      lineHeight = 38.sp,
      letterSpacing = if (isPersian) 0.sp else 4.sp
    ),
    headlineSmall = TextStyle(
      fontFamily = primary,
      fontWeight = FontWeight.SemiBold,
      fontSize = 20.sp,
      lineHeight = 28.sp,
      letterSpacing = if (isPersian) 0.sp else 0.5.sp
    ),
    titleMedium = TextStyle(
      fontFamily = primary,
      fontWeight = FontWeight.SemiBold,
      fontSize = 16.sp,
      lineHeight = 22.sp,
      letterSpacing = if (isPersian) 0.sp else 0.2.sp
    ),
    titleSmall = TextStyle(
      fontFamily = primary,
      fontWeight = FontWeight.Medium,
      fontSize = 13.sp,
      lineHeight = 18.sp,
      letterSpacing = if (isPersian) 0.sp else 1.2.sp
    ),
    bodyMedium = TextStyle(
      fontFamily = primary,
      fontWeight = FontWeight.Normal,
      fontSize = 14.sp,
      lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
      fontFamily = primary,
      fontWeight = FontWeight.Normal,
      fontSize = 12.sp,
      lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
      fontFamily = primary,
      fontWeight = FontWeight.Medium,
      fontSize = 12.sp,
      lineHeight = 16.sp,
      letterSpacing = if (isPersian) 0.sp else 0.6.sp
    ),
    labelSmall = TextStyle(
      fontFamily = JetBrainsMonoFontFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp,
      lineHeight = 16.sp
    )
  )
}
