package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.AvatarStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle

@Composable
fun LiquidGlassSurface(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(22.dp),
  onClick: (() -> Unit)? = null,
  accentTint: Color? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val style = LocalObsidianStyle.current
  val baseColor = accentTint?.copy(alpha = 0.14f) ?: style.glassSurface
  val borderColor = accentTint?.copy(alpha = 0.45f) ?: style.glassEdge
  val topBrush =
    Brush.verticalGradient(
      colors = listOf(style.topHighlight, Color.Transparent),
    )

  Surface(
    modifier =
      modifier
        .clip(shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    shape = shape,
    color = baseColor,
    border = BorderStroke(1.dp, borderColor),
  ) {
    Column(
      modifier =
        Modifier.drawBehind {
          drawRect(brush = topBrush, topLeft = Offset.Zero, size = size.copy(height = size.height * 0.45f))
        },
      content = content,
    )
  }
}

@Composable
fun LiquidGlassPill(
  selected: Boolean,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: ImageVector? = null,
) {
  val style = LocalObsidianStyle.current
  val bg = if (selected) style.accent.copy(alpha = 0.22f) else style.glassSurface
  val border = if (selected) style.accent.copy(alpha = 0.7f) else style.glassEdge
  val contentColor = if (selected) style.textPrimary else style.textSecondary

  Surface(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(50))
        .clickable(onClick = onClick),
    shape = RoundedCornerShape(50),
    color = bg,
    border = BorderStroke(1.dp, border),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (leadingIcon != null) {
        Icon(
          imageVector = leadingIcon,
          contentDescription = null,
          tint = if (selected) style.accent else contentColor,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = contentColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ObsidianTopBar(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  onBack: (() -> Unit)? = null,
  actions: @Composable RowScope.() -> Unit = {},
) {
  val style = LocalObsidianStyle.current
  Row(
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (onBack != null) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("top_bar_back"),
      ) {
        Icon(
          imageVector = ObsidianIcons.BackArrow,
          contentDescription = stringResource(R.string.action_back),
          tint = style.textPrimary,
        )
      }
      Spacer(Modifier.width(4.dp))
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.headlineMedium,
        color = style.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = style.textSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    Row(verticalAlignment = Alignment.CenterVertically, content = actions)
  }
}

@Composable
fun ContactAvatar(
  name: String,
  photoUri: String?,
  modifier: Modifier = Modifier,
  size: Dp = 46.dp,
  isFavorite: Boolean = false,
  highlightColor: Color? = null,
) {
  val style = LocalObsidianStyle.current
  val shape =
    when (style.avatarStyle) {
      AvatarStyle.CIRCLE -> CircleShape
      AvatarStyle.SQUIRCLE -> RoundedCornerShape(size * 0.34f)
      AvatarStyle.MINIMAL -> RoundedCornerShape(10.dp)
    }
  val initials =
    name
      .trim()
      .split(Regex("\\s+"))
      .filter { it.isNotBlank() }
      .take(2)
      .joinToString("") { it.first().uppercaseChar().toString() }
      .ifBlank { "#" }

  val ringColor = highlightColor ?: if (isFavorite) style.accent else style.glassEdge

  Box(
    modifier =
      modifier
        .size(size)
        .clip(shape)
        .background(style.blackSurface)
        .border(1.dp, ringColor.copy(alpha = 0.7f), shape),
    contentAlignment = Alignment.Center,
  ) {
    if (!photoUri.isNullOrBlank() && style.avatarStyle != AvatarStyle.MINIMAL) {
      AsyncImage(
        model = Uri.parse(photoUri),
        contentDescription = name,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
    } else {
      Text(
        text = initials,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = MaterialTheme.typography.titleMedium.fontSize,
        color = highlightColor ?: if (isFavorite) style.accent else style.textPrimary,
      )
    }
  }
}

@Composable
fun PermissionGateCard(
  icon: ImageVector,
  title: String,
  description: String,
  onRequestPermission: () -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String = "permission_gate_card",
) {
  val style = LocalObsidianStyle.current
  LiquidGlassSurface(modifier = modifier.fillMaxWidth().testTag(testTag)) {
    Column(
      modifier = Modifier.padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier.size(44.dp)
              .clip(CircleShape)
              .background(style.accent.copy(alpha = 0.16f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(imageVector = icon, contentDescription = null, tint = style.accent)
        }
        Spacer(Modifier.width(12.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge,
          color = style.textPrimary,
        )
      }
      Text(
        text = description,
        style = MaterialTheme.typography.bodyLarge,
        color = style.textSecondary,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
          onClick = onRequestPermission,
          colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTag}_grant"),
        ) {
          Text(stringResource(R.string.action_grant_permission))
        }
        OutlinedButton(
          onClick = onOpenSettings,
          border = BorderStroke(1.dp, style.glassEdge),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTag}_settings"),
        ) {
          Text(stringResource(R.string.action_open_settings), color = style.textPrimary)
        }
      }
    }
  }
}

@Composable
fun EmptyGlassState(
  icon: ImageVector,
  title: String,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
) {
  val style = LocalObsidianStyle.current
  LiquidGlassSurface(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = style.accent.copy(alpha = 0.8f),
        modifier = Modifier.size(34.dp),
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = style.textPrimary,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = style.textSecondary,
        )
      }
    }
  }
}
