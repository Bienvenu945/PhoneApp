package com.example.ui.theme

import androidx.compose.ui.graphics.Color

object ObsidianTokens {
  // Dark Surfaces
  val PureAmoled = Color(0xFF000000)
  val Obsidian = Color(0xFF050607)
  val BlackSurface = Color(0xFF0B0D0F)
  val GlassSurface = Color(0xFF14171A)
  val GlassEdge = Color(0xFF292D33)
  val IceWhite = Color(0xFFF0F3F6)
  val Mist = Color(0xFFA9B4C1)

  // Light Surfaces (Glacier Frosted Pearl)
  val GlacierLightBg = Color(0xFFF3F6FA)
  val GlacierSurface = Color(0xFFE6ECF3)
  val GlacierGlassSurface = Color(0xFFFFFFFF)
  val GlacierGlassEdge = Color(0xFFC8D4E2)
  val GlacierInkPrimary = Color(0xFF0D141C)
  val GlacierInkSecondary = Color(0xFF526173)

  // Dark Accents
  val IceBlue = Color(0xFF8EA9C2)
  val SilverAccent = Color(0xFFC6CDD6)
  val VioletAccent = Color(0xFFA697D6)
  val GreenAccent = Color(0xFF8BBF9F)
  val IncomingGreen = Color(0xFFBFD8C7)
  val AlertRed = Color(0xFFD97979)
  val WarmAmber = Color(0xFFE0B884)

  // High-contrast Light Accents
  val LightIceBlue = Color(0xFF335F87)
  val LightSilverAccent = Color(0xFF495666)
  val LightVioletAccent = Color(0xFF5E4CA6)
  val LightGreenAccent = Color(0xFF2B7A56)
  val LightIncomingGreen = Color(0xFF247A53)
  val LightAlertRed = Color(0xFFC43D3D)
}

enum class SurfaceMode {
  AMOLED,
  OBSIDIAN,
  LIGHT,
}

enum class GlassIntensity(val surfaceAlpha: Float, val edgeAlpha: Float, val highlightAlpha: Float) {
  SUBTLE(surfaceAlpha = 0.56f, edgeAlpha = 0.45f, highlightAlpha = 0.06f),
  BALANCED(surfaceAlpha = 0.72f, edgeAlpha = 0.68f, highlightAlpha = 0.11f),
  ACCENTUATED(surfaceAlpha = 0.86f, edgeAlpha = 0.90f, highlightAlpha = 0.16f),
}

enum class AccentPalette(
  val color: Color,
  val lightColor: Color,
  val labelFr: String,
  val labelEn: String,
) {
  ICE_BLUE(ObsidianTokens.IceBlue, ObsidianTokens.LightIceBlue, "Bleu Glacé", "Ice Blue"),
  SILVER(ObsidianTokens.SilverAccent, ObsidianTokens.LightSilverAccent, "Argent", "Silver"),
  VIOLET(ObsidianTokens.VioletAccent, ObsidianTokens.LightVioletAccent, "Violet", "Violet"),
  GREEN(ObsidianTokens.GreenAccent, ObsidianTokens.LightGreenAccent, "Sauge", "Sage Green"),
}

enum class DigitScale(val multiplier: Float) {
  COMPACT(0.88f),
  STANDARD(1.0f),
  LARGE(1.16f),
}

enum class AvatarStyle {
  CIRCLE,
  SQUIRCLE,
  MINIMAL,
}

enum class StartTab {
  DIALER,
  CONTACTS,
  RECENTS,
}

data class ObsidianSettings(
  val surfaceMode: SurfaceMode = SurfaceMode.AMOLED,
  val glassIntensity: GlassIntensity = GlassIntensity.SUBTLE,
  val accentPalette: AccentPalette = AccentPalette.ICE_BLUE,
  val digitScale: DigitScale = DigitScale.STANDARD,
  val avatarStyle: AvatarStyle = AvatarStyle.CIRCLE,
  val reducedTransparency: Boolean = false,
  val reducedMotion: Boolean = false,
  val startTab: StartTab = StartTab.DIALER,
  val hapticsEnabled: Boolean = true,
  val confirmBeforeCall: Boolean = false,
  val t9Enabled: Boolean = true,
  val frequentContactsEnabled: Boolean = true,
  val postCallSummaryEnabled: Boolean = true,
  val remindersEnabled: Boolean = true,
)
