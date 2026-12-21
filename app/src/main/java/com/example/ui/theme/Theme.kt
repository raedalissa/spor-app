package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors =
  lightColorScheme(
    primary = SlatePrimary,
    onPrimary = SlateOnPrimary,
    primaryContainer = SlatePrimaryContainer,
    onPrimaryContainer = SlateOnPrimaryContainer,
    secondary = AmberSecondary,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberSecondaryContainer,
    onSecondaryContainer = AmberOnSecondaryContainer,
    tertiary = SageTertiary,
    onTertiary = SlateOnPrimary,
    tertiaryContainer = SageTertiaryContainer,
    onTertiaryContainer = SageOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = StatusAbsent,
    errorContainer = StatusAbsentContainer,
  )

private val ColorErrorDark = Color(0xFFF28B82)

private val DarkColors =
  darkColorScheme(
    primary = SlatePrimaryDark,
    onPrimary = SlateOnPrimaryContainer,
    primaryContainer = SlatePrimary,
    onPrimaryContainer = SlatePrimaryContainer,
    secondary = AmberSecondaryDark,
    onSecondary = AmberOnSecondaryContainer,
    secondaryContainer = AmberOnSecondaryContainer,
    onSecondaryContainer = AmberSecondaryContainer,
    tertiary = SageTertiaryDark,
    onTertiary = SageOnTertiaryContainer,
    tertiaryContainer = SageOnTertiaryContainer,
    onTertiaryContainer = SageTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = ColorErrorDark,
  )

private val BlackGoldColors =
  darkColorScheme(
    primary = GoldPrimary,
    onPrimary = GoldOnPrimary,
    primaryContainer = GoldContainer,
    onPrimaryContainer = GoldOnContainer,
    secondary = GoldBright,
    onSecondary = GoldOnPrimary,
    secondaryContainer = ObsidianSurfaceElevated,
    onSecondaryContainer = GoldBright,
    tertiary = SageTertiaryDark,
    onTertiary = SageOnTertiaryContainer,
    tertiaryContainer = Color(0xFF102A22),
    onTertiaryContainer = SageTertiaryDark,
    background = ObsidianBackground,
    onBackground = ObsidianOnSurface,
    surface = ObsidianSurface,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianOnSurfaceVariant,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutline,
    error = GoldStatusError,
    onError = Color(0xFF280B0C),
    errorContainer = GoldStatusErrorContainer,
    onErrorContainer = GoldStatusError,
  )

@Immutable
data class AcademyThemeTokens(
  val isBlackGold: Boolean,
  val accentGold: Color,
  val accentGoldSoft: Color,
  val cardBorderColor: Color,
  val subtleGoldBorderColor: Color,
  val cardGradientBrush: Brush,
  val heroGradientBrush: Brush,
  val goldBrush: Brush,
  val iconBadgeBg: Color,
  val iconBadgeTint: Color,
)

private val StandardTokens =
  AcademyThemeTokens(
    isBlackGold = false,
    accentGold = SlatePrimary,
    accentGoldSoft = AmberSecondary,
    cardBorderColor = LightOutline.copy(alpha = 0.7f),
    subtleGoldBorderColor = SlatePrimary.copy(alpha = 0.28f),
    cardGradientBrush = Brush.verticalGradient(listOf(LightSurface, LightSurface)),
    heroGradientBrush =
      Brush.horizontalGradient(
        listOf(
          SlatePrimary.copy(alpha = 0.94f),
          SlatePrimary.copy(alpha = 0.76f),
        ),
      ),
    goldBrush = Brush.linearGradient(listOf(SlatePrimary, AmberSecondary)),
    iconBadgeBg = SlatePrimaryContainer,
    iconBadgeTint = SlatePrimary,
  )

private val StandardDarkTokens =
  AcademyThemeTokens(
    isBlackGold = false,
    accentGold = SlatePrimaryDark,
    accentGoldSoft = AmberSecondaryDark,
    cardBorderColor = DarkOutline.copy(alpha = 0.85f),
    subtleGoldBorderColor = SlatePrimaryDark.copy(alpha = 0.35f),
    cardGradientBrush = Brush.verticalGradient(listOf(DarkSurface, DarkSurface)),
    heroGradientBrush =
      Brush.horizontalGradient(
        listOf(
          Color(0xFF0E2347).copy(alpha = 0.94f),
          Color(0xFF1A3A6E).copy(alpha = 0.80f),
        ),
      ),
    goldBrush = Brush.linearGradient(listOf(SlatePrimaryDark, AmberSecondaryDark)),
    iconBadgeBg = DarkSurfaceVariant,
    iconBadgeTint = SlatePrimaryDark,
  )

private val BlackGoldTokens =
  AcademyThemeTokens(
    isBlackGold = true,
    accentGold = GoldPrimary,
    accentGoldSoft = GoldBright,
    cardBorderColor = ObsidianOutline,
    subtleGoldBorderColor = ObsidianGoldBorder,
    cardGradientBrush =
      Brush.linearGradient(
        listOf(
          ObsidianSurface,
          ObsidianSurfaceGradientEnd,
        ),
      ),
    heroGradientBrush =
      Brush.horizontalGradient(
        listOf(
          Color(0xFF0A0A0D).copy(alpha = 0.95f),
          Color(0xFF1C170C).copy(alpha = 0.88f),
          Color(0xFF0E0E12).copy(alpha = 0.80f),
        ),
      ),
    goldBrush = Brush.linearGradient(listOf(GoldBright, GoldPrimary, GoldDeep)),
    iconBadgeBg = GoldContainer,
    iconBadgeTint = GoldPrimary,
  )

val LocalAcademyThemeTokens = staticCompositionLocalOf { StandardTokens }

val RingFlowShapes =
  Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun RingFlowTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  blackGoldTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      blackGoldTheme -> BlackGoldColors
      darkTheme -> DarkColors
      else -> LightColors
    }
  val tokens =
    when {
      blackGoldTheme -> BlackGoldTokens
      darkTheme -> StandardDarkTokens
      else -> StandardTokens
    }
  CompositionLocalProvider(LocalAcademyThemeTokens provides tokens) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = RingFlowTypography,
      shapes = RingFlowShapes,
      content = content,
    )
  }
}
