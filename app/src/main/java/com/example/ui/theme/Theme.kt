package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class CampusExtendedColors(
  val mintHighlight: Color,
  val mintContainer: Color,
  val emeraldAction: Color,
  val urgentCoral: Color,
  val sageBorder: Color,
  val sandAccent: Color,
  val sandContainer: Color,
  val oliveAccent: Color,
  val starAmber: Color,
  val sakuraSoftPink: Color,
  val sakuraLightBlush: Color,
  val sakuraCherryPink: Color,
  val sakuraDeepPetal: Color,
  val sakuraWarmCanvas: Color,
  val sakuraBranchDark: Color,
  val sakuraBranchMid: Color,
)

val LocalCampusColors = staticCompositionLocalOf {
  CampusExtendedColors(
    mintHighlight = MintGreen,
    mintContainer = MintSoft,
    emeraldAction = EmeraldAction,
    urgentCoral = UrgentCoral,
    sageBorder = SageGrey,
    sandAccent = SandBeige,
    sandContainer = SandSoft,
    oliveAccent = OliveGreen,
    starAmber = AmberStar,
    sakuraSoftPink = SakuraSoftPink,
    sakuraLightBlush = SakuraLightBlush,
    sakuraCherryPink = SakuraCherryPink,
    sakuraDeepPetal = SakuraDeepPetal,
    sakuraWarmCanvas = SakuraWarmCanvas,
    sakuraBranchDark = SakuraBranchDark,
    sakuraBranchMid = SakuraBranchMid,
  )
}

private val LightCampusScheme =
  lightColorScheme(
    primary = DarkGreen,
    onPrimary = PureWhite,
    primaryContainer = MintSoft,
    onPrimaryContainer = DarkGreen,
    secondary = OliveGreen,
    onSecondary = PureWhite,
    secondaryContainer = SandSoft,
    onSecondaryContainer = InkDark,
    tertiary = MintGreen,
    onTertiary = DarkGreenDeep,
    tertiaryContainer = SandBeige,
    onTertiaryContainer = DarkGreenDeep,
    background = SoftCanvas,
    onBackground = InkDark,
    surface = PureWhite,
    onSurface = InkDark,
    surfaceVariant = SageSurface,
    onSurfaceVariant = InkMuted,
    outline = SageGrey,
    outlineVariant = CardHairline,
    error = ErrorCrimson,
    onError = PureWhite,
    errorContainer = ErrorSoft,
    onErrorContainer = ErrorCrimson,
  )

private val DarkCampusScheme =
  darkColorScheme(
    primary = MintGreen,
    onPrimary = DarkGreenDeep,
    primaryContainer = DarkGreen,
    onPrimaryContainer = MintSoft,
    secondary = SandBeige,
    onSecondary = DarkGreenDeep,
    secondaryContainer = OliveGreen,
    onSecondaryContainer = PureWhite,
    tertiary = MintGreen,
    onTertiary = DarkGreenDeep,
    background = Color(0xFF0A1611),
    onBackground = Color(0xFFECF2EE),
    surface = Color(0xFF102019),
    onSurface = Color(0xFFECF2EE),
    surfaceVariant = Color(0xFF1A2D24),
    onSurfaceVariant = SageGrey,
    outline = Color(0xFF3E5347),
  )

val CampusShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun CampusLoopTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkCampusScheme else LightCampusScheme
  val extended =
    CampusExtendedColors(
      mintHighlight = MintGreen,
      mintContainer = if (darkTheme) DarkGreen else MintSoft,
      emeraldAction = if (darkTheme) MintGreen else EmeraldAction,
      urgentCoral = if (darkTheme) Color(0xFFF28B82) else UrgentCoral,
      sageBorder = SageGrey,
      sandAccent = SandBeige,
      sandContainer = if (darkTheme) Color(0xFF28261B) else SandSoft,
      oliveAccent = OliveGreen,
      starAmber = AmberStar,
      sakuraSoftPink = SakuraSoftPink,
      sakuraLightBlush = SakuraLightBlush,
      sakuraCherryPink = SakuraCherryPink,
      sakuraDeepPetal = SakuraDeepPetal,
      sakuraWarmCanvas = if (darkTheme) Color(0xFF141114) else SakuraWarmCanvas,
      sakuraBranchDark = SakuraBranchDark,
      sakuraBranchMid = SakuraBranchMid,
    )

  CompositionLocalProvider(LocalCampusColors provides extended) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = CampusTypography,
      shapes = CampusShapes,
      content = content,
    )
  }
}
