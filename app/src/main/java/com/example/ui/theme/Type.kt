package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val FredokaFontFamily = FontFamily(
  Font(R.font.fredoka, FontWeight.Normal),
  Font(R.font.fredoka, FontWeight.Medium),
  Font(R.font.fredoka, FontWeight.SemiBold),
  Font(R.font.fredoka, FontWeight.Bold),
  Font(R.font.fredoka, FontWeight.ExtraBold),
  Font(R.font.fredoka, FontWeight.Black),
)

val Baloo2FontFamily = FontFamily(
  Font(R.font.baloo_2, FontWeight.Normal),
  Font(R.font.baloo_2, FontWeight.Medium),
  Font(R.font.baloo_2, FontWeight.SemiBold),
  Font(R.font.baloo_2, FontWeight.Bold),
  Font(R.font.baloo_2, FontWeight.ExtraBold),
  Font(R.font.baloo_2, FontWeight.Black),
)

// Backwards-compatible aliases so existing components inherit Baloo 2 & Fredoka seamlessly.
val LilitaOneFontFamily = Baloo2FontFamily
val NunitoFontFamily = FredokaFontFamily
val PlusJakartaFontFamily = FredokaFontFamily

val LudoTypography = Typography(
  displayLarge = TextStyle(
    fontFamily = Baloo2FontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 42.sp,
    lineHeight = 46.sp,
    letterSpacing = 0.2.sp,
  ),
  headlineLarge = TextStyle(
    fontFamily = Baloo2FontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 31.sp,
    lineHeight = 35.sp,
    letterSpacing = 0.2.sp,
  ),
  headlineMedium = TextStyle(
    fontFamily = Baloo2FontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 24.sp,
    lineHeight = 29.sp,
    letterSpacing = 0.15.sp,
  ),
  headlineSmall = TextStyle(
    fontFamily = Baloo2FontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 22.sp,
    lineHeight = 26.sp,
    letterSpacing = 0.15.sp,
  ),
  titleLarge = TextStyle(
    fontFamily = Baloo2FontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 20.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.2.sp,
  ),
  titleMedium = TextStyle(
    fontFamily = Baloo2FontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 17.sp,
    lineHeight = 22.sp,
    letterSpacing = 0.15.sp,
  ),
  titleSmall = TextStyle(
    fontFamily = Baloo2FontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.1.sp,
  ),
  bodyLarge = TextStyle(
    fontFamily = FredokaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = FredokaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 14.sp,
    lineHeight = 19.sp,
  ),
  bodySmall = TextStyle(
    fontFamily = FredokaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
  labelLarge = TextStyle(
    fontFamily = Baloo2FontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 15.sp,
    lineHeight = 18.sp,
    letterSpacing = 0.15.sp,
  ),
  labelMedium = TextStyle(
    fontFamily = FredokaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
  ),
  labelSmall = TextStyle(
    fontFamily = FredokaFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 11.sp,
    lineHeight = 14.sp,
  ),
)
