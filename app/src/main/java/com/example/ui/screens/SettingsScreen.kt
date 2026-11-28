package com.example.ui.screens

import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObsidianTopBar
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AvatarStyle
import com.example.ui.theme.DigitScale
import com.example.ui.theme.GlassIntensity
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.theme.StartTab
import com.example.ui.theme.SurfaceMode
import com.example.ui.viewmodel.MainViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  mainViewModel: MainViewModel,
  onBack: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val settings by mainViewModel.settings.collectAsStateWithLifecycle()
  val permissionsAudit by mainViewModel.permissionsAudit.collectAsStateWithLifecycle()
  val isDefaultDialer by mainViewModel.isDefaultDialer.collectAsStateWithLifecycle()
  val simAccounts by mainViewModel.simAccounts.collectAsStateWithLifecycle()

  val roleLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      mainViewModel.refreshAll()
      if (result.resultCode == Activity.RESULT_OK) {
        mainViewModel.showMessage("Obsidian Phone défini par défaut")
      }
    }

  val permLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      mainViewModel.refreshAll()
    }

  Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 700.dp)) {
      ObsidianTopBar(title = stringResource(R.string.tools_settings), onBack = onBack)

      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Appearance
        item {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(stringResource(R.string.settings_appearance), style = MaterialTheme.typography.titleMedium, color = style.accent)

              Text(stringResource(R.string.settings_surface_mode), style = MaterialTheme.typography.labelLarge, color = style.textSecondary)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill(
                  selected = settings.surfaceMode == SurfaceMode.AMOLED,
                  label = stringResource(R.string.settings_surface_amoled),
                  onClick = { mainViewModel.updateSettings { it.copy(surfaceMode = SurfaceMode.AMOLED) } },
                )
                LiquidGlassPill(
                  selected = settings.surfaceMode == SurfaceMode.OBSIDIAN,
                  label = stringResource(R.string.settings_surface_obsidian),
                  onClick = { mainViewModel.updateSettings { it.copy(surfaceMode = SurfaceMode.OBSIDIAN) } },
                )
                LiquidGlassPill(
                  selected = settings.surfaceMode == SurfaceMode.LIGHT,
                  label = stringResource(R.string.settings_surface_light),
                  onClick = { mainViewModel.updateSettings { it.copy(surfaceMode = SurfaceMode.LIGHT) } },
                )
              }

              Text(stringResource(R.string.settings_glass_intensity), style = MaterialTheme.typography.labelLarge, color = style.textSecondary)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill(
                  selected = settings.glassIntensity == GlassIntensity.SUBTLE,
                  label = stringResource(R.string.settings_glass_subtle),
                  onClick = { mainViewModel.updateSettings { it.copy(glassIntensity = GlassIntensity.SUBTLE) } },
                )
                LiquidGlassPill(
                  selected = settings.glassIntensity == GlassIntensity.BALANCED,
                  label = stringResource(R.string.settings_glass_balanced),
                  onClick = { mainViewModel.updateSettings { it.copy(glassIntensity = GlassIntensity.BALANCED) } },
                )
                LiquidGlassPill(
                  selected = settings.glassIntensity == GlassIntensity.ACCENTUATED,
                  label = stringResource(R.string.settings_glass_accentuated),
                  onClick = { mainViewModel.updateSettings { it.copy(glassIntensity = GlassIntensity.ACCENTUATED) } },
                )
              }

              Text(stringResource(R.string.settings_accent), style = MaterialTheme.typography.labelLarge, color = style.textSecondary)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccentPalette.entries.forEach { palette ->
                  LiquidGlassPill(
                    selected = settings.accentPalette == palette,
                    label = palette.labelFr,
                    onClick = { mainViewModel.updateSettings { it.copy(accentPalette = palette) } },
                  )
                }
              }

              Text(stringResource(R.string.settings_digit_scale), style = MaterialTheme.typography.labelLarge, color = style.textSecondary)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill(
                  selected = settings.digitScale == DigitScale.COMPACT,
                  label = "Compact",
                  onClick = { mainViewModel.updateSettings { it.copy(digitScale = DigitScale.COMPACT) } },
                )
                LiquidGlassPill(
                  selected = settings.digitScale == DigitScale.STANDARD,
                  label = "Standard",
                  onClick = { mainViewModel.updateSettings { it.copy(digitScale = DigitScale.STANDARD) } },
                )
                LiquidGlassPill(
                  selected = settings.digitScale == DigitScale.LARGE,
                  label = "Grand",
                  onClick = { mainViewModel.updateSettings { it.copy(digitScale = DigitScale.LARGE) } },
                )
              }

              Text(stringResource(R.string.settings_avatar_style), style = MaterialTheme.typography.labelLarge, color = style.textSecondary)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill(
                  selected = settings.avatarStyle == AvatarStyle.CIRCLE,
                  label = "Cercle",
                  onClick = { mainViewModel.updateSettings { it.copy(avatarStyle = AvatarStyle.CIRCLE) } },
                )
                LiquidGlassPill(
                  selected = settings.avatarStyle == AvatarStyle.SQUIRCLE,
                  label = "Squircle",
                  onClick = { mainViewModel.updateSettings { it.copy(avatarStyle = AvatarStyle.SQUIRCLE) } },
                )
                LiquidGlassPill(
                  selected = settings.avatarStyle == AvatarStyle.MINIMAL,
                  label = "Initiales",
                  onClick = { mainViewModel.updateSettings { it.copy(avatarStyle = AvatarStyle.MINIMAL) } },
                )
              }

              SettingToggleRow(
                label = stringResource(R.string.settings_reduced_transparency),
                checked = settings.reducedTransparency,
                onCheckedChange = { v -> mainViewModel.updateSettings { it.copy(reducedTransparency = v) } },
              )
              SettingToggleRow(
                label = stringResource(R.string.settings_reduced_motion),
                checked = settings.reducedMotion,
                onCheckedChange = { v -> mainViewModel.updateSettings { it.copy(reducedMotion = v) } },
              )
            }
          }
        }

        // Behavior
        item {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(stringResource(R.string.settings_behavior), style = MaterialTheme.typography.titleMedium, color = style.accent)

              Text(stringResource(R.string.settings_start_tab), style = MaterialTheme.typography.labelLarge, color = style.textSecondary)
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidGlassPill(
                  selected = settings.startTab == StartTab.DIALER,
                  label = stringResource(R.string.nav_dialer),
                  onClick = { mainViewModel.updateSettings { it.copy(startTab = StartTab.DIALER) } },
                )
                LiquidGlassPill(
                  selected = settings.startTab == StartTab.CONTACTS,
                  label = stringResource(R.string.nav_contacts),
                  onClick = { mainViewModel.updateSettings { it.copy(startTab = StartTab.CONTACTS) } },
                )
                LiquidGlassPill(
                  selected = settings.startTab == StartTab.RECENTS,
                  label = stringResource(R.string.nav_recents),
                  onClick = { mainViewModel.updateSettings { it.copy(startTab = StartTab.RECENTS) } },
                )
              }

              SettingToggleRow(
                label = stringResource(R.string.settings_haptics),
                checked = settings.hapticsEnabled,
                onCheckedChange = { v -> mainViewModel.updateSettings { it.copy(hapticsEnabled = v) } },
              )
              SettingToggleRow(
                label = stringResource(R.string.settings_confirm_call),
                checked = settings.confirmBeforeCall,
                onCheckedChange = { v -> mainViewModel.updateSettings { it.copy(confirmBeforeCall = v) } },
              )
              SettingToggleRow(
                label = stringResource(R.string.settings_t9),
                checked = settings.t9Enabled,
                onCheckedChange = { v -> mainViewModel.updateSettings { it.copy(t9Enabled = v) } },
              )
              SettingToggleRow(
                label = stringResource(R.string.settings_frequent),
                checked = settings.frequentContactsEnabled,
                onCheckedChange = { v -> mainViewModel.updateSettings { it.copy(frequentContactsEnabled = v) } },
              )
              SettingToggleRow(
                label = stringResource(R.string.settings_postcall),
                checked = settings.postCallSummaryEnabled,
                onCheckedChange = { v -> mainViewModel.updateSettings { it.copy(postCallSummaryEnabled = v) } },
              )
              SettingToggleRow(
                label = stringResource(R.string.settings_reminders_enabled),
                checked = settings.remindersEnabled,
                onCheckedChange = { v -> mainViewModel.updateSettings { it.copy(remindersEnabled = v) } },
              )
            }
          }
        }

        // Permissions & Role Audit
        item {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(stringResource(R.string.settings_permissions), style = MaterialTheme.typography.titleMedium, color = style.accent)

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Rôle Téléphone par défaut", style = MaterialTheme.typography.bodyLarge, color = style.textPrimary)
                if (isDefaultDialer) {
                  Text("Actif", color = style.incomingGreen)
                } else {
                  Button(
                    onClick = {
                      val intent = mainViewModel.createDefaultDialerIntent()
                      if (intent != null) roleLauncher.launch(intent)
                      else mainViewModel.openAppSettings()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
                  ) {
                    Text(stringResource(R.string.action_grant_permission))
                  }
                }
              }

              permissionsAudit.forEach { perm ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(perm.titleFr, style = MaterialTheme.typography.bodyLarge, color = style.textPrimary)
                    Text(perm.purposeFr, style = MaterialTheme.typography.bodyMedium, color = style.textSecondary)
                  }
                  Spacer(Modifier.width(8.dp))
                  if (perm.granted) {
                    Text("Accordée", style = MaterialTheme.typography.labelLarge, color = style.incomingGreen)
                  } else {
                    OutlinedButton(onClick = { permLauncher.launch(perm.permission) }) {
                      Text(stringResource(R.string.action_grant_permission), color = style.accent)
                    }
                  }
                }
              }

              OutlinedButton(
                onClick = { mainViewModel.openAppSettings() },
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(stringResource(R.string.action_open_settings), color = style.textPrimary)
              }
            }
          }
        }

        // About & Device Capabilities
        item {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(stringResource(R.string.settings_about), style = MaterialTheme.typography.titleMedium, color = style.accent)
              Text(
                text = "${stringResource(R.string.app_name)} · v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodyLarge,
                color = style.textPrimary,
              )
              Text(stringResource(R.string.app_tagline), style = MaterialTheme.typography.bodyMedium, color = style.textSecondary)
              Text(
                text =
                  "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) · " +
                    "Comptes SIM détectés : ${simAccounts.size} · " +
                    "Blocage système : ${if (isDefaultDialer) "Disponible" else "Mode liste locale"}",
                style = MaterialTheme.typography.bodyMedium,
                color = style.textSecondary,
              )
              Text(
                text = "${stringResource(R.string.about_email_label)} : ${stringResource(R.string.about_developer_email)}",
                style = MaterialTheme.typography.bodyMedium,
                color = style.textPrimary,
              )
              Text(
                text = "${stringResource(R.string.about_phone_label)} : ${stringResource(R.string.about_developer_phone)}",
                style = MaterialTheme.typography.bodyMedium,
                color = style.textPrimary,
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

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyLarge,
      color = LocalObsidianStyle.current.textPrimary,
      modifier = Modifier.weight(1f),
    )
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
