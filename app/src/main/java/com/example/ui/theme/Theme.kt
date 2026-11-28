package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ObsidianStyle(
  val isLight: Boolean,
  val background: Color,
  val blackSurface: Color,
  val glassSurface: Color,
  val glassEdge: Color,
  val topHighlight: Color,
  val accent: Color,
  val textPrimary: Color,
  val textSecondary: Color,
  val incomingGreen: Color,
  val alertRed: Color,
  val reducedMotion: Boolean,
  val reducedTransparency: Boolean,
  val digitScale: Float,
  val avatarStyle: AvatarStyle,
)

val LocalObsidianStyle = staticCompositionLocalOf {
  ObsidianStyle(
    isLight = false,
    background = ObsidianTokens.PureAmoled,
    blackSurface = ObsidianTokens.BlackSurface,
    glassSurface = ObsidianTokens.GlassSurface.copy(alpha = 0.56f),
    glassEdge = ObsidianTokens.GlassEdge.copy(alpha = 0.45f),
    topHighlight = Color.White.copy(alpha = 0.06f),
    accent = ObsidianTokens.IceBlue,
    textPrimary = ObsidianTokens.IceWhite,
    textSecondary = ObsidianTokens.Mist,
    incomingGreen = ObsidianTokens.IncomingGreen,
    alertRed = ObsidianTokens.AlertRed,
    reducedMotion = false,
    reducedTransparency = false,
    digitScale = 1.0f,
    avatarStyle = AvatarStyle.CIRCLE,
  )
}

private val ObsidianShapes =
  Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun ObsidianTheme(
  settings: ObsidianSettings = ObsidianSettings(),
  content: @Composable () -> Unit,
) {
  val isLight = settings.surfaceMode == SurfaceMode.LIGHT
  val bg =
    when (settings.surfaceMode) {
      SurfaceMode.AMOLED -> ObsidianTokens.PureAmoled
      SurfaceMode.OBSIDIAN -> ObsidianTokens.Obsidian
      SurfaceMode.LIGHT -> ObsidianTokens.GlacierLightBg
    }

  val accent = if (isLight) settings.accentPalette.lightColor else settings.accentPalette.color
  val glassAlpha =
    if (settings.reducedTransparency) 0.98f
    else if (isLight) (settings.glassIntensity.surfaceAlpha + 0.18f).coerceAtMost(0.95f)
    else settings.glassIntensity.surfaceAlpha
  val edgeAlpha = if (settings.reducedTransparency) 0.92f else settings.glassIntensity.edgeAlpha
  val highlightAlpha =
    if (settings.reducedTransparency) 0.04f
    else if (isLight) settings.glassIntensity.highlightAlpha + 0.25f
    else settings.glassIntensity.highlightAlpha

  val style =
    if (isLight) {
      ObsidianStyle(
        isLight = true,
        background = bg,
        blackSurface = ObsidianTokens.GlacierSurface,
        glassSurface = ObsidianTokens.GlacierGlassSurface.copy(alpha = glassAlpha),
        glassEdge = ObsidianTokens.GlacierGlassEdge.copy(alpha = edgeAlpha),
        topHighlight = Color.White.copy(alpha = highlightAlpha),
        accent = accent,
        textPrimary = ObsidianTokens.GlacierInkPrimary,
        textSecondary = ObsidianTokens.GlacierInkSecondary,
        incomingGreen = ObsidianTokens.LightIncomingGreen,
        alertRed = ObsidianTokens.LightAlertRed,
        reducedMotion = settings.reducedMotion,
        reducedTransparency = settings.reducedTransparency,
        digitScale = settings.digitScale.multiplier,
        avatarStyle = settings.avatarStyle,
      )
    } else {
      ObsidianStyle(
        isLight = false,
        background = bg,
        blackSurface = ObsidianTokens.BlackSurface,
        glassSurface = ObsidianTokens.GlassSurface.copy(alpha = glassAlpha),
        glassEdge = ObsidianTokens.GlassEdge.copy(alpha = edgeAlpha),
        topHighlight = Color.White.copy(alpha = highlightAlpha),
        accent = accent,
        textPrimary = ObsidianTokens.IceWhite,
        textSecondary = ObsidianTokens.Mist,
        incomingGreen = ObsidianTokens.IncomingGreen,
        alertRed = ObsidianTokens.AlertRed,
        reducedMotion = settings.reducedMotion,
        reducedTransparency = settings.reducedTransparency,
        digitScale = settings.digitScale.multiplier,
        avatarStyle = settings.avatarStyle,
      )
    }

  val colorScheme =
    if (isLight) {
      lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = 0.14f),
        onPrimaryContainer = ObsidianTokens.GlacierInkPrimary,
        secondary = ObsidianTokens.GlacierInkSecondary,
        onSecondary = Color.White,
        secondaryContainer = ObsidianTokens.GlacierSurface,
        onSecondaryContainer = ObsidianTokens.GlacierInkPrimary,
        tertiary = ObsidianTokens.LightIncomingGreen,
        onTertiary = Color.White,
        background = bg,
        onBackground = ObsidianTokens.GlacierInkPrimary,
        surface = ObsidianTokens.GlacierGlassSurface,
        onSurface = ObsidianTokens.GlacierInkPrimary,
        surfaceVariant = ObsidianTokens.GlacierSurface,
        onSurfaceVariant = ObsidianTokens.GlacierInkSecondary,
        outline = ObsidianTokens.GlacierGlassEdge,
        outlineVariant = ObsidianTokens.GlacierGlassEdge.copy(alpha = 0.7f),
        error = ObsidianTokens.LightAlertRed,
        onError = Color.White,
      )
    } else {
      darkColorScheme(
        primary = accent,
        onPrimary = ObsidianTokens.PureAmoled,
        primaryContainer = accent.copy(alpha = 0.18f),
        onPrimaryContainer = ObsidianTokens.IceWhite,
        secondary = ObsidianTokens.Mist,
        onSecondary = ObsidianTokens.PureAmoled,
        secondaryContainer = ObsidianTokens.GlassSurface,
        onSecondaryContainer = ObsidianTokens.IceWhite,
        tertiary = ObsidianTokens.IncomingGreen,
        onTertiary = ObsidianTokens.PureAmoled,
        background = bg,
        onBackground = ObsidianTokens.IceWhite,
        surface = ObsidianTokens.BlackSurface,
        onSurface = ObsidianTokens.IceWhite,
        surfaceVariant = ObsidianTokens.GlassSurface,
        onSurfaceVariant = ObsidianTokens.Mist,
        outline = ObsidianTokens.GlassEdge,
        outlineVariant = ObsidianTokens.GlassEdge.copy(alpha = 0.6f),
        error = ObsidianTokens.AlertRed,
        onError = ObsidianTokens.PureAmoled,
      )
    }

  CompositionLocalProvider(LocalObsidianStyle provides style) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = ObsidianTypography,
      shapes = ObsidianShapes,
      content = content,
    )
  }
}
