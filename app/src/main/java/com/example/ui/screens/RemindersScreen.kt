package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.CallReminderEntity
import com.example.domain.PhoneFormatter
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObsidianTopBar
import com.example.ui.components.PermissionGateCard
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RemindersScreen(
  mainViewModel: MainViewModel,
  onBack: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val context = LocalContext.current
  val reminders by mainViewModel.reminders.collectAsStateWithLifecycle()
  var selectedSection by remember { mutableIntStateOf(0) } // 0=Upcoming, 1=Overdue, 2=Completed
  var showCreateDialog by remember { mutableStateOf(false) }

  var hasNotifPerm by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED,
    )
  }
  val notifLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotifPerm = granted
      mainViewModel.refreshAll()
    }

  val now = System.currentTimeMillis()
  val displayed: List<CallReminderEntity> =
    remember(reminders, selectedSection, now) {
      when (selectedSection) {
        0 -> reminders.filter { !it.completed && it.dueAtMillis >= now }
        1 -> reminders.filter { !it.completed && it.dueAtMillis < now }
        else -> reminders.filter { it.completed }
      }
    }
  val fmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

  Scaffold(
    containerColor = style.background,
    floatingActionButton = {
      FloatingActionButton(
        onClick = { showCreateDialog = true },
        shape = CircleShape,
        containerColor = style.accent,
        contentColor = style.background,
        modifier = Modifier.testTag("reminders_fab_add"),
      ) {
        Icon(ObsidianIcons.Add, contentDescription = stringResource(R.string.reminders_new))
      }
    },
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(modifier = Modifier.fillMaxSize().widthIn(max = 700.dp)) {
        ObsidianTopBar(title = stringResource(R.string.tools_reminders), onBack = onBack)

        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          PermissionGateCard(
            icon = ObsidianIcons.Bell,
            title = stringResource(R.string.notif_channel_reminders),
            description = "Autorisez les notifications locales pour être alerté lors des rappels planifiés.",
            onRequestPermission = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
            onOpenSettings = { mainViewModel.openAppSettings() },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LiquidGlassPill(
            selected = selectedSection == 0,
            label = stringResource(R.string.reminders_upcoming),
            onClick = { selectedSection = 0 },
          )
          LiquidGlassPill(
            selected = selectedSection == 1,
            label = stringResource(R.string.reminders_overdue),
            onClick = { selectedSection = 1 },
          )
          LiquidGlassPill(
            selected = selectedSection == 2,
            label = stringResource(R.string.reminders_completed),
            onClick = { selectedSection = 2 },
          )
        }

        if (displayed.isEmpty()) {
          Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            EmptyGlassState(
              icon = ObsidianIcons.Bell,
              title = stringResource(R.string.reminders_empty),
            )
          }
        } else {
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(displayed, key = { it.id }) { rem ->
              LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = rem.contactName.ifBlank { rem.phoneNumber },
                        style = MaterialTheme.typography.titleMedium,
                        color = style.textPrimary,
                      )
                      Text(
                        text = PhoneFormatter.formatDisplay(rem.phoneNumber),
                        fontFamily = JetBrainsMonoFontFamily,
                        color = style.textSecondary,
                      )
                    }
                    IconButton(onClick = { mainViewModel.placeCall(rem.phoneNumber) }) {
                      Icon(ObsidianIcons.CallHandset, contentDescription = stringResource(R.string.action_call), tint = style.incomingGreen)
                    }
                  }
                  if (rem.note.isNotBlank()) {
                    Text(rem.note, style = MaterialTheme.typography.bodyMedium, color = style.textPrimary)
                  }
                  Text(
                    text = fmt.format(Date(rem.dueAtMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!rem.completed && rem.dueAtMillis < now) style.alertRed else style.accent,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!rem.completed) {
                      OutlinedButton(onClick = { mainViewModel.snoozeReminder(rem, 3_600_000L) }) {
                        Icon(ObsidianIcons.Schedule, contentDescription = null, tint = style.textSecondary)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.reminders_snooze_1h), color = style.textPrimary)
                      }
                      Button(
                        onClick = { mainViewModel.completeReminder(rem.id, true) },
                        colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
                      ) {
                        Icon(ObsidianIcons.Check, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.reminders_complete))
                      }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { mainViewModel.deleteReminder(rem.id) }) {
                      Icon(ObsidianIcons.Delete, contentDescription = stringResource(R.string.action_delete), tint = style.alertRed)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    QuickReminderDialog(
      contactName = "",
      phoneNumber = "",
      allowEditingRecipient = true,
      onDismiss = { showCreateDialog = false },
      onSave = { note, dueMillis ->
        // Fallback if using direct QuickReminderDialog; custom dialog below handles name/number
        showCreateDialog = false
      },
      onSaveFull = { name, phone, note, dueMillis ->
        mainViewModel.createReminder(name, phone, "", note, dueMillis)
        showCreateDialog = false
      },
    )
  }
}

@Composable
fun QuickReminderDialog(
  contactName: String,
  phoneNumber: String,
  allowEditingRecipient: Boolean = false,
  onDismiss: () -> Unit,
  onSave: (note: String, dueAtMillis: Long) -> Unit,
  onSaveFull: ((name: String, phone: String, note: String, dueAtMillis: Long) -> Unit)? = null,
) {
  val style = LocalObsidianStyle.current
  var nameInput by remember { mutableStateOf(contactName) }
  var phoneInput by remember { mutableStateOf(phoneNumber) }
  var noteInput by remember { mutableStateOf("") }
  var delayMinutes by remember { mutableLongStateOf(60L) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.reminders_new)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (allowEditingRecipient) {
          OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text(stringResource(R.string.contact_first_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = phoneInput,
            onValueChange = { phoneInput = it },
            label = { Text(stringResource(R.string.contact_phone_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        OutlinedTextField(
          value = noteInput,
          onValueChange = { noteInput = it },
          label = { Text(stringResource(R.string.incall_note)) },
          placeholder = { Text("Objet du rappel…") },
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          LiquidGlassPill(selected = delayMinutes == 15L, label = "15 min", onClick = { delayMinutes = 15L })
          LiquidGlassPill(selected = delayMinutes == 60L, label = "1 h", onClick = { delayMinutes = 60L })
          LiquidGlassPill(selected = delayMinutes == 1440L, label = "Demain", onClick = { delayMinutes = 1440L })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val due = System.currentTimeMillis() + delayMinutes * 60_000L
          if (onSaveFull != null) onSaveFull(nameInput, phoneInput, noteInput, due)
          else onSave(noteInput, due)
        },
        enabled = phoneInput.isNotBlank(),
        colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
