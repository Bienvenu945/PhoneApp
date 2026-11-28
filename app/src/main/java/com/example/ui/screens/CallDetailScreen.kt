package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntry
import com.example.domain.PhoneFormatter
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObsidianTopBar
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CallDetailScreen(
  entryId: Long,
  mainViewModel: MainViewModel,
  onBack: () -> Unit,
  onCreateContactWithNumber: (String) -> Unit,
  onOpenContact: (Long) -> Unit,
) {
  val style = LocalObsidianStyle.current
  val context = LocalContext.current
  val callLogs by mainViewModel.callLogs.collectAsStateWithLifecycle()
  val contacts by mainViewModel.contacts.collectAsStateWithLifecycle()
  val isDefaultDialer by mainViewModel.isDefaultDialer.collectAsStateWithLifecycle()

  val entry: CallLogEntry? = remember(callLogs, entryId) { callLogs.firstOrNull { it.id == entryId } }
  val matchedContact =
    remember(contacts, entry) {
      entry?.let { e ->
        contacts.firstOrNull { c -> c.phones.any { PhoneFormatter.numbersMatch(it.number, e.number) } }
      }
    }

  var showBlockConfirm by remember { mutableStateOf(false) }
  var showAddExistingPicker by remember { mutableStateOf(false) }
  var showReminderDialog by remember { mutableStateOf(false) }

  val dateFmt = remember { SimpleDateFormat("EEEE dd MMMM · HH:mm", Locale.getDefault()) }

  Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 700.dp)) {
      ObsidianTopBar(title = stringResource(R.string.call_detail_title), onBack = onBack)

      if (entry == null) {
        Column(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(stringResource(R.string.recents_empty), color = style.textSecondary)
        }
        return@Column
      }

      val isBlocked = mainViewModel.isNumberBlockedOrSpam(entry.number)
      val stats = remember(callLogs, entry.number) { mainViewModel.getStatsForNumber(entry.number) }

      LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ContactAvatar(
                name = entry.contactName ?: entry.number,
                photoUri = entry.photoUri,
                size = 76.dp,
              )
              Text(
                text =
                  entry.contactName
                    ?: PhoneFormatter.formatDisplay(entry.number).ifBlank { stringResource(R.string.unknown_number) },
                style = MaterialTheme.typography.headlineMedium,
                color = style.textPrimary,
              )
              if (entry.number.isNotBlank()) {
                Text(
                  text = PhoneFormatter.formatDisplay(entry.number),
                  fontFamily = JetBrainsMonoFontFamily,
                  fontSize = 15.sp,
                  color = style.textSecondary,
                )
              }
              val dirLabel =
                when (entry.direction) {
                  CallDirection.INCOMING -> stringResource(R.string.call_type_incoming)
                  CallDirection.OUTGOING -> stringResource(R.string.call_type_outgoing)
                  CallDirection.MISSED -> stringResource(R.string.call_type_missed)
                  CallDirection.REJECTED -> stringResource(R.string.call_type_rejected)
                  CallDirection.BLOCKED -> stringResource(R.string.call_type_blocked)
                }
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DirectionIcon(entry.direction)
                Text(text = "$dirLabel · ${PhoneFormatter.formatDuration(entry.durationSeconds)}", color = style.textPrimary)
              }
              Text(
                text = dateFmt.format(Date(entry.timestampMillis)),
                style = MaterialTheme.typography.bodyMedium,
                color = style.textSecondary,
              )
              if (!entry.simLabel.isNullOrBlank()) {
                Text(text = entry.simLabel, style = MaterialTheme.typography.labelSmall, color = style.accent)
              }
            }
          }
        }

        // Actions
        item {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = { mainViewModel.placeCall(entry.number) },
                  enabled = entry.number.isNotBlank(),
                  colors = ButtonDefaults.buttonColors(containerColor = style.incomingGreen, contentColor = style.background),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(ObsidianIcons.CallHandset, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text(stringResource(R.string.action_call))
                }
                OutlinedButton(
                  onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("phone", entry.number))
                    mainViewModel.showMessage(context.getString(R.string.copied_to_clipboard))
                  },
                  enabled = entry.number.isNotBlank(),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(ObsidianIcons.Copy, contentDescription = null, tint = style.textPrimary)
                  Spacer(Modifier.width(6.dp))
                  Text(stringResource(R.string.action_copy), color = style.textPrimary)
                }
              }

              if (matchedContact != null) {
                OutlinedButton(
                  onClick = { onOpenContact(matchedContact.id) },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text("${stringResource(R.string.nav_contacts)} : ${matchedContact.displayName}", color = style.accent)
                }
              } else if (entry.number.isNotBlank()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  OutlinedButton(
                    onClick = { onCreateContactWithNumber(entry.number) },
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(ObsidianIcons.PersonAdd, contentDescription = null, tint = style.accent)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.call_detail_create_contact), color = style.accent)
                  }
                  OutlinedButton(
                    onClick = { showAddExistingPicker = true },
                    modifier = Modifier.weight(1f),
                  ) {
                    Icon(ObsidianIcons.PersonSearch, contentDescription = null, tint = style.textPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.call_detail_add_existing), color = style.textPrimary)
                  }
                }
              }

              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                  onClick = { showReminderDialog = true },
                  enabled = entry.number.isNotBlank(),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(ObsidianIcons.Bell, contentDescription = null, tint = style.accent)
                  Spacer(Modifier.width(6.dp))
                  Text(stringResource(R.string.incall_reminder), color = style.accent)
                }
                OutlinedButton(
                  onClick = {
                    if (isBlocked) mainViewModel.unblockNumber(entry.number)
                    else showBlockConfirm = true
                  },
                  enabled = entry.number.isNotBlank(),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(ObsidianIcons.Block, contentDescription = null, tint = style.alertRed)
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (isBlocked) stringResource(R.string.call_detail_unblock) else stringResource(R.string.call_detail_block),
                    color = style.alertRed,
                  )
                }
              }

              TextButton(
                onClick = {
                  mainViewModel.deleteCallLogEntries(listOf(entry.id))
                  onBack()
                },
                modifier = Modifier.align(Alignment.End),
              ) {
                Icon(ObsidianIcons.Delete, contentDescription = null, tint = style.alertRed)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_delete), color = style.alertRed)
              }
            }
          }
        }

        // Contact Call Stats
        item {
          LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = stringResource(R.string.call_stats_title),
                style = MaterialTheme.typography.labelLarge,
                color = style.textSecondary,
              )
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                StatCell(label = stringResource(R.string.call_stats_total), value = stats.totalCalls.toString())
                StatCell(
                  label = stringResource(R.string.call_stats_duration),
                  value = PhoneFormatter.formatDuration(stats.totalDurationSeconds),
                )
                StatCell(label = stringResource(R.string.call_stats_missed), value = stats.missedToReturn.toString())
              }
            }
          }
        }
      }

      if (showBlockConfirm) {
        AlertDialog(
          onDismissRequest = { showBlockConfirm = false },
          title = { Text(stringResource(R.string.block_confirm_title)) },
          text = {
            Text(
              if (isDefaultDialer) stringResource(R.string.block_system_desc)
              else stringResource(R.string.block_local_desc),
            )
          },
          confirmButton = {
            Button(
              onClick = {
                mainViewModel.blockOrMarkSpam(entry.number)
                showBlockConfirm = false
              },
              colors = ButtonDefaults.buttonColors(containerColor = style.alertRed, contentColor = style.background),
            ) {
              Text(stringResource(R.string.action_confirm))
            }
          },
          dismissButton = {
            TextButton(onClick = { showBlockConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
          },
        )
      }

      if (showAddExistingPicker) {
        AlertDialog(
          onDismissRequest = { showAddExistingPicker = false },
          title = { Text(stringResource(R.string.call_detail_add_existing)) },
          text = {
            LazyColumn(modifier = Modifier.height(280.dp)) {
              items(contacts.take(60), key = { it.id }) { contact ->
                TextButton(
                  onClick = {
                    mainViewModel.addPhoneToExistingContact(contact.id, entry.number) {
                      showAddExistingPicker = false
                    }
                  },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(contact.displayName, color = style.textPrimary)
                }
              }
            }
          },
          confirmButton = {},
          dismissButton = {
            TextButton(onClick = { showAddExistingPicker = false }) { Text(stringResource(R.string.action_cancel)) }
          },
        )
      }

      if (showReminderDialog) {
        QuickReminderDialog(
          contactName = entry.contactName ?: entry.number,
          phoneNumber = entry.number,
          onDismiss = { showReminderDialog = false },
          onSave = { note, dueMillis ->
            mainViewModel.createReminder(
              contactName = entry.contactName.orEmpty(),
              phoneNumber = entry.number,
              lookupKey = matchedContact?.lookupKey.orEmpty(),
              note = note,
              dueAtMillis = dueMillis,
            )
            showReminderDialog = false
          },
        )
      }
    }
  }
}

@Composable
private fun StatCell(label: String, value: String) {
  val style = LocalObsidianStyle.current
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      fontFamily = JetBrainsMonoFontFamily,
      fontSize = 18.sp,
      fontWeight = FontWeight.SemiBold,
      color = style.accent,
    )
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = style.textSecondary)
  }
}
