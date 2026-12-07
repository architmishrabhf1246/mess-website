package com.architmishra.messledger.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val label: String) {
  SYSTEM("Auto"),
  LIGHT("Light"),
  DARK("Dark")
}

@Immutable
data class MessPalette(
  val isDark: Boolean,
  val bg: Color,
  val surface: Color,
  val surfaceSubtle: Color,
  val border: Color,
  val borderStrong: Color,
  val text: Color,
  val textMuted: Color,
  val accent: Color,
  val accentDark: Color,
  val accentSoft: Color,
  val checkedBg: Color,
  val checkedBorder: Color,
  val amber: Color,
  val amberSoft: Color,
  val amberBorder: Color,
  val amberText: Color,
  val danger: Color,
  val dangerSoft: Color,
  val dangerBorder: Color,
  val pillBg: Color,
  val trackBg: Color,
  val checkboxEmptyBg: Color,
  val segmentActiveBg: Color,
  val stepperCheckedBg: Color
)

val MessLightPalette = MessPalette(
  isDark = false,
  bg = Color(0xFFF6F4EF),
  surface = Color(0xFFFFFFFF),
  surfaceSubtle = Color(0xFFFAF9F6),
  border = Color(0xFFE4DFD5),
  borderStrong = Color(0xFFCFC8BA),
  text = Color(0xFF1C1917),
  textMuted = Color(0xFF6B655D),
  accent = Color(0xFF0F766E),
  accentDark = Color(0xFF0D5E57),
  accentSoft = Color(0xFFE6F4F2),
  checkedBg = Color(0xFFF2FBF9),
  checkedBorder = Color(0xFF99D5CC),
  amber = Color(0xFFB45309),
  amberSoft = Color(0xFFFEF3C7),
  amberBorder = Color(0xFFFCD34D),
  amberText = Color(0xFF78350F),
  danger = Color(0xFFB91C1C),
  dangerSoft = Color(0xFFFEE2E2),
  dangerBorder = Color(0xFFFCA5A5),
  pillBg = Color(0xFFEFECE4),
  trackBg = Color(0xFFEDE9E0),
  checkboxEmptyBg = Color(0xFFFFFFFF),
  segmentActiveBg = Color(0xFFFFFFFF),
  stepperCheckedBg = Color(0xFFFFFFFF)
)

val MessDarkPalette = MessPalette(
  isDark = true,
  bg = Color(0xFF0E1110),
  surface = Color(0xFF161A19),
  surfaceSubtle = Color(0xFF1E2321),
  border = Color(0xFF29302E),
  borderStrong = Color(0xFF39423F),
  text = Color(0xFFF1F5F3),
  textMuted = Color(0xFF9BA6A1),
  accent = Color(0xFF14B8A6),
  accentDark = Color(0xFF0D9488),
  accentSoft = Color(0xFF132C28),
  checkedBg = Color(0xFF112421),
  checkedBorder = Color(0xFF1F544C),
  amber = Color(0xFFF59E0B),
  amberSoft = Color(0xFF282012),
  amberBorder = Color(0xFF5C461B),
  amberText = Color(0xFFFCD34D),
  danger = Color(0xFFF87171),
  dangerSoft = Color(0xFF2C1616),
  dangerBorder = Color(0xFF632828),
  pillBg = Color(0xFF222826),
  trackBg = Color(0xFF262D2B),
  checkboxEmptyBg = Color(0xFF161A19),
  segmentActiveBg = Color(0xFF282F2D),
  stepperCheckedBg = Color(0xFF18312D)
)

val LocalMessColors = staticCompositionLocalOf { MessLightPalette }

// Material3 light/dark tokens
val primaryLight = Color(0xFF0F766E)
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFE6F4F2)
val onPrimaryContainerLight = Color(0xFF0D5E57)
val secondaryLight = Color(0xFF6B655D)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFFEFECE4)
val onSecondaryContainerLight = Color(0xFF1C1917)
val tertiaryLight = Color(0xFFB45309)
val errorLight = Color(0xFFB91C1C)
val backgroundLight = Color(0xFFF6F4EF)
val onBackgroundLight = Color(0xFF1C1917)
val surfaceLight = Color(0xFFFFFFFF)
val onSurfaceLight = Color(0xFF1C1917)
val surfaceVariantLight = Color(0xFFFAF9F6)
val onSurfaceVariantLight = Color(0xFF6B655D)
val outlineLight = Color(0xFFCFC8BA)
val outlineVariantLight = Color(0xFFE4DFD5)

val primaryDark = Color(0xFF0D9488)
val onPrimaryDark = Color(0xFFFFFFFF)
val primaryContainerDark = Color(0xFF132C28)
val onPrimaryContainerDark = Color(0xFF5EEAD4)
val secondaryDark = Color(0xFF9BA6A1)
val onSecondaryDark = Color(0xFF101413)
val secondaryContainerDark = Color(0xFF222826)
val onSecondaryContainerDark = Color(0xFFF1F5F3)
val tertiaryDark = Color(0xFFF59E0B)
val errorDark = Color(0xFFF87171)
val backgroundDark = Color(0xFF0E1110)
val onBackgroundDark = Color(0xFFF1F5F3)
val surfaceDark = Color(0xFF161A19)
val onSurfaceDark = Color(0xFFF1F5F3)
val surfaceVariantDark = Color(0xFF1E2321)
val onSurfaceVariantDark = Color(0xFF9BA6A1)
val outlineDark = Color(0xFF39423F)
val outlineVariantDark = Color(0xFF29302E)
