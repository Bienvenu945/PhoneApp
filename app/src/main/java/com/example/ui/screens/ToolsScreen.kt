package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObsidianTopBar
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.viewmodel.MainViewModel

@Composable
fun ToolsScreen(
  mainViewModel: MainViewModel,
  onOpenContactManagement: () -> Unit,
  onOpenReminders: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAbout: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val isDefaultDialer by mainViewModel.isDefaultDialer.collectAsStateWithLifecycle()
  val reminders by mainViewModel.reminders.collectAsStateWithLifecycle()
  val spamEntries by mainViewModel.spamEntries.collectAsStateWithLifecycle()
  val systemBlocked by mainViewModel.systemBlockedNumbers.collectAsStateWithLifecycle()
  var showBlockingDialog by remember { mutableStateOf(false) }

  val now = System.currentTimeMillis()
  val overdueCount = reminders.count { !it.completed && it.dueAtMillis < now }

  val roleLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      mainViewModel.refreshAll()
      if (result.resultCode == Activity.RESULT_OK) {
        mainViewModel.showMessage("Obsidian Phone défini par défaut")
      }
    }

  Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 700.dp)) {
      ObsidianTopBar(title = stringResource(R.string.tools_title))

      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Default Dialer Role Card
        item {
          LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth().testTag("tools_default_dialer_card"),
            accentTint = if (isDefaultDialer) style.incomingGreen else style.accent,
          ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                  imageVector = if (isDefaultDialer) ObsidianIcons.ShieldCheck else ObsidianIcons.PhoneDialing,
                  contentDescription = null,
                  tint = if (isDefaultDialer) style.incomingGreen else style.accent,
                )
                Text(
                  text =
                    if (isDefaultDialer) stringResource(R.string.tools_default_dialer_active)
                    else stringResource(R.string.tools_default_dialer_inactive),
                  style = MaterialTheme.typography.titleMedium,
                  color = style.textPrimary,
                )
              }
              Text(
                text = stringResource(R.string.tools_default_dialer_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = style.textSecondary,
              )
              if (!isDefaultDialer) {
                Button(
                  onClick = {
                    val intent = mainViewModel.createDefaultDialerIntent()
                    if (intent != null) roleLauncher.launch(intent)
                    else mainViewModel.openAppSettings()
                  },
                  colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
                  modifier = Modifier.testTag("tools_request_dialer_role_btn"),
                ) {
                  Text(stringResource(R.string.tools_default_dialer_inactive))
                }
              }
            }
          }
        }

        item {
          ToolHubCard(
            icon = ObsidianIcons.FolderSync,
            title = stringResource(R.string.tools_contacts_mgmt),
            subtitle = stringResource(R.string.tools_contacts_mgmt_desc),
            onClick = onOpenContactManagement,
            testTag = "tools_card_management",
          )
        }

        item {
          ToolHubCard(
            icon = ObsidianIcons.Block,
            title = stringResource(R.string.tools_protection),
            subtitle = "${stringResource(R.string.tools_protection_desc)} (${(spamEntries.size + systemBlocked.size)})",
            onClick = { showBlockingDialog = true },
            testTag = "tools_card_protection",
          )
        }

        item {
          ToolHubCard(
            icon = ObsidianIcons.Bell,
            title = stringResource(R.string.tools_reminders),
            subtitle = stringResource(R.string.tools_reminders_desc),
            badge = if (overdueCount > 0) overdueCount.toString() else null,
            onClick = onOpenReminders,
            testTag = "tools_card_reminders",
          )
        }

        item {
          ToolHubCard(
            icon = ObsidianIcons.Sliders,
            title = stringResource(R.string.tools_settings),
            subtitle = stringResource(R.string.tools_settings_desc),
            onClick = onOpenSettings,
            testTag = "tools_card_settings",
          )
        }

        item {
          ToolHubCard(
            icon = ObsidianIcons.Info,
            title = stringResource(R.string.tools_about),
            subtitle = stringResource(R.string.tools_about_desc),
            onClick = onOpenAbout,
            testTag = "tools_card_about",
          )
        }
      }
    }
  }

  if (showBlockingDialog) {
    var newNumber by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showBlockingDialog = false },
      title = { Text(stringResource(R.string.tools_protection)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text =
              if (isDefaultDialer) stringResource(R.string.block_system_desc)
              else stringResource(R.string.block_local_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = style.textSecondary,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = newNumber,
              onValueChange = { newNumber = it },
              label = { Text(stringResource(R.string.contact_phone_label)) },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = {
                if (newNumber.isNotBlank()) {
                  mainViewModel.blockOrMarkSpam(newNumber)
                  newNumber = ""
                }
              },
            ) {
              Icon(ObsidianIcons.Add, contentDescription = stringResource(R.string.call_detail_block), tint = style.accent)
            }
          }
          val combined = (systemBlocked + spamEntries.map { it.rawNumber }).distinct()
          if (combined.isEmpty()) {
            Text(stringResource(R.string.no_results), style = MaterialTheme.typography.bodyMedium, color = style.textSecondary)
          } else {
            combined.forEach { num ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(num, fontFamily = JetBrainsMonoFontFamily, color = style.textPrimary)
                IconButton(onClick = { mainViewModel.unblockNumber(num) }) {
                  Icon(ObsidianIcons.Delete, contentDescription = stringResource(R.string.call_detail_unblock), tint = style.alertRed)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showBlockingDialog = false }) { Text(stringResource(R.string.action_close)) }
      },
    )
  }
}

@Composable
private fun ToolHubCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  testTag: String,
  badge: String? = null,
) {
  val style = LocalObsidianStyle.current
  LiquidGlassSurface(
    modifier = Modifier.fillMaxWidth().testTag(testTag),
    onClick = onClick,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = style.accent,
        modifier = Modifier.size(26.dp),
      )
      Spacer(Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = style.textPrimary)
        Spacer(Modifier.height(2.dp))
        Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = style.textSecondary)
      }
      if (badge != null) {
        Surface(
          shape = RoundedCornerShape(50),
          color = style.alertRed.copy(alpha = 0.22f),
          border = BorderStroke(1.dp, style.alertRed),
        ) {
          Text(
            text = badge,
            fontFamily = JetBrainsMonoFontFamily,
            color = style.alertRed,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
          )
        }
        Spacer(Modifier.width(6.dp))
      }
      Icon(
        imageVector = ObsidianIcons.ChevronRight,
        contentDescription = null,
        tint = style.textSecondary,
      )
    }
  }
}
