package com.example.echoesmanor.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Display serif for castle wing titles, Chore Book headers, dialogue speaker names,
 * and mystery dossier stamps; crisp sans-serif for HUD counters, buttons, and dense UI.
 * Both system families render Uzbek Latin modifiers (U+02BB ʻ and U+02BC ʼ) natively.
 */
val DisplayFontFamily: FontFamily = FontFamily.Serif
val UiFontFamily: FontFamily = FontFamily.SansSerif

object ManorTextStyles {
  val HudCounter: TextStyle =
    TextStyle(
      fontFamily = UiFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 13.sp,
      lineHeight = 16.sp,
      letterSpacing = 0.sp,
      fontFeatureSettings = "tnum",
    )

  val HudTimer: TextStyle =
    TextStyle(
      fontFamily = UiFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 10.sp,
      lineHeight = 12.sp,
      letterSpacing = 0.1.sp,
      fontFeatureSettings = "tnum",
    )

  val TileLevelBadge: TextStyle =
    TextStyle(
      fontFamily = UiFontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 10.sp,
      lineHeight = 12.sp,
      letterSpacing = 0.sp,
      fontFeatureSettings = "tnum",
    )

  val ServeCta: TextStyle =
    TextStyle(
      fontFamily = UiFontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 12.sp,
      lineHeight = 14.sp,
      letterSpacing = 0.4.sp,
    )

  val MysteryStamp: TextStyle =
    TextStyle(
      fontFamily = DisplayFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 15.sp,
      lineHeight = 20.sp,
      letterSpacing = 0.3.sp,
    )
}

val Typography =
  Typography(
    displayLarge =
      TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.25).sp,
      ),
    displayMedium =
      TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
      ),
    displaySmall =
      TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
      ),
    headlineLarge =
      TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.sp,
      ),
    headlineMedium =
      TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
      ),
    headlineSmall =
      TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
      ),
    titleLarge =
      TextStyle(
        fontFamily = DisplayFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
      ),
    titleMedium =
      TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
      ),
    titleSmall =
      TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
      ),
    bodyLarge =
      TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp,
      ),
    bodyMedium =
      TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
      ),
    bodySmall =
      TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.25.sp,
      ),
    labelLarge =
      TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
      ),
    labelMedium =
      TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp,
        fontFeatureSettings = "tnum",
      ),
    labelSmall =
      TextStyle(
        fontFamily = UiFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 0.3.sp,
        fontFeatureSettings = "tnum",
      ),
  )
