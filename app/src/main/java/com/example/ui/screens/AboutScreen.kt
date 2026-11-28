package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObsidianTopBar
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.viewmodel.MainViewModel

@Composable
fun AboutScreen(
  mainViewModel: MainViewModel,
  onBack: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val context = LocalContext.current
  val isDefaultDialer by mainViewModel.isDefaultDialer.collectAsStateWithLifecycle()
  val simAccounts by mainViewModel.simAccounts.collectAsStateWithLifecycle()

  val developerEmail = stringResource(R.string.about_developer_email)
  val developerPhone = stringResource(R.string.about_developer_phone)
  val emailCopiedMsg = stringResource(R.string.about_email_copied)
  val phoneCopiedMsg = stringResource(R.string.copied_to_clipboard)

  Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 700.dp)) {
      ObsidianTopBar(title = stringResource(R.string.about_title), onBack = onBack)

      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Brand & App Overview
        item {
          LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth().testTag("about_hero_card"),
            accentTint = style.accent,
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Surface(
                modifier = Modifier.size(68.dp),
                shape = CircleShape,
                color = style.accent.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, style.accent.copy(alpha = 0.6f)),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = ObsidianIcons.PhoneDialing,
                    contentDescription = stringResource(R.string.app_name),
                    tint = style.accent,
                    modifier = Modifier.size(32.dp),
                  )
                }
              }

              Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = style.textPrimary,
                fontWeight = FontWeight.SemiBold,
              )

              Surface(
                shape = RoundedCornerShape(50),
                color = style.blackSurface,
                border = BorderStroke(1.dp, style.glassEdge),
              ) {
                Text(
                  text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${stringResource(R.string.app_tagline)}",
                  fontFamily = JetBrainsMonoFontFamily,
                  style = MaterialTheme.typography.labelMedium,
                  color = style.accent,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
              }

              Text(
                text = stringResource(R.string.about_description),
                style = MaterialTheme.typography.bodyMedium,
                color = style.textSecondary,
                textAlign = TextAlign.Center,
              )
            }
          }
        }

        // Developer & Contact Card
        item {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth().testTag("about_contact_card")) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = stringResource(R.string.about_contact_section),
                style = MaterialTheme.typography.titleMedium,
                color = style.accent,
              )

              AboutContactRow(
                icon = ObsidianIcons.Email,
                label = stringResource(R.string.about_email_label),
                value = developerEmail,
                onClick = {
                  val mailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$developerEmail"))
                  runCatching { context.startActivity(mailIntent) }
                },
                onCopy = {
                  copyToClipboard(context, "email", developerEmail)
                  mainViewModel.showMessage(emailCopiedMsg)
                },
                testTag = "about_email_row",
              )

              AboutContactRow(
                icon = ObsidianIcons.CallHandset,
                label = stringResource(R.string.about_phone_label),
                value = developerPhone,
                onClick = {
                  val dialUri = Uri.parse("tel:${developerPhone.replace(" ", "")}")
                  runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, dialUri)) }
                },
                onCopy = {
                  copyToClipboard(context, "phone", developerPhone)
                  mainViewModel.showMessage(phoneCopiedMsg)
                },
                testTag = "about_phone_row",
              )
            }
          }
        }

        // Capabilities & Privacy
        item {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth().testTag("about_capabilities_card")) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = stringResource(R.string.about_capabilities_section),
                style = MaterialTheme.typography.titleMedium,
                color = style.accent,
              )
              Text(
                text =
                  "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · " +
                    "Comptes SIM détectés : ${simAccounts.size} · " +
                    "Blocage système : ${if (isDefaultDialer) "Disponible" else "Mode liste locale"}",
                style = MaterialTheme.typography.bodyMedium,
                color = style.textSecondary,
              )
              Spacer(Modifier.height(2.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = ObsidianIcons.ShieldCheck,
                  contentDescription = null,
                  tint = style.incomingGreen,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = stringResource(R.string.about_privacy_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = style.accent,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AboutContactRow(
  icon: ImageVector,
  label: String,
  value: String,
  onClick: () -> Unit,
  onCopy: () -> Unit,
  testTag: String,
) {
  val style = LocalObsidianStyle.current
  Surface(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(16.dp),
    color = style.blackSurface,
    border = BorderStroke(1.dp, style.glassEdge),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(CircleShape)
            .background(style.accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = style.accent,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = style.textSecondary,
        )
        Text(
          text = value,
          fontFamily = JetBrainsMonoFontFamily,
          style = MaterialTheme.typography.bodyMedium,
          color = style.textPrimary,
        )
      }
      IconButton(
        onClick = onCopy,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("${testTag}_copy"),
      ) {
        Icon(
          imageVector = ObsidianIcons.Copy,
          contentDescription = stringResource(R.string.action_copy),
          tint = style.textSecondary,
        )
      }
    }
  }
}

private fun copyToClipboard(context: Context, label: String, text: String) {
  val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
  cm?.setPrimaryClip(ClipData.newPlainText(label, text))
}
