package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.CallReminderEntity
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactDetail
import com.example.data.model.ContactDraft
import com.example.domain.PhoneFormatter
import com.example.ui.components.ContactAvatar
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObsidianTopBar
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ToolsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ContactDetailScreen(
  contactId: Long,
  mainViewModel: MainViewModel,
  toolsViewModel: ToolsViewModel,
  onBack: () -> Unit,
  onOpenQrForContact: (Long) -> Unit,
) {
  val style = LocalObsidianStyle.current
  val context = LocalContext.current
  var detail by remember(contactId) { mutableStateOf<ContactDetail?>(null) }
  var loading by remember(contactId) { mutableStateOf(true) }
  var showEditDialog by remember { mutableStateOf(false) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var showReminderDialog by remember { mutableStateOf(false) }

  LaunchedEffect(contactId) {
    loading = true
    detail = mainViewModel.loadContactDetail(contactId)
    loading = false
  }

  val contact = detail
  val noteKey =
    remember(contact) {
      contact?.lookupKey?.takeIf { it.isNotBlank() }
        ?: contact?.phones?.firstOrNull()?.normalizedNumber
        ?: "contact_$contactId"
    }
  val storedNote by mainViewModel.observePrivateNote(noteKey).collectAsStateWithLifecycle(null)
  var noteText by remember(noteKey, storedNote?.noteText) { mutableStateOf(storedNote?.noteText.orEmpty()) }

  val allReminders by mainViewModel.reminders.collectAsStateWithLifecycle()
  val contactReminders =
    remember(allReminders, contact) {
      val phones = contact?.phones?.map { it.number }.orEmpty()
      allReminders.filter { r ->
        (contact?.lookupKey?.isNotBlank() == true && r.contactLookupKey == contact.lookupKey) ||
          phones.any { PhoneFormatter.numbersMatch(it, r.phoneNumber) }
      }
    }

  val callLogs by mainViewModel.callLogs.collectAsStateWithLifecycle()
  val contactHistory: List<CallLogEntry> =
    remember(callLogs, contact) {
      val numbers = contact?.phones?.map { it.number }.orEmpty()
      if (numbers.isEmpty()) emptyList()
      else mainViewModel.getHistoryForContact(numbers).take(15)
    }

  val dateFmt = remember { SimpleDateFormat("dd MMM · HH:mm", Locale.getDefault()) }

  Column(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 700.dp)) {
      ObsidianTopBar(
        title = contact?.displayName ?: stringResource(R.string.nav_contacts),
        onBack = onBack,
        actions = {
          if (contact != null) {
            IconButton(
              onClick = {
                val next = !contact.isStarred
                detail = contact.copy(isStarred = next)
                mainViewModel.toggleFavorite(contact.id, next)
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_star_btn"),
            ) {
              Icon(
                imageVector = if (contact.isStarred) ObsidianIcons.StarFilled else ObsidianIcons.StarOutline,
                contentDescription = stringResource(R.string.contacts_favorites),
                tint = if (contact.isStarred) style.accent else style.textSecondary,
              )
            }
            IconButton(
              onClick = { showEditDialog = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_edit_btn"),
            ) {
              Icon(ObsidianIcons.Edit, contentDescription = stringResource(R.string.action_edit), tint = style.textPrimary)
            }
            IconButton(
              onClick = { showDeleteConfirm = true },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("detail_delete_btn"),
            ) {
              Icon(ObsidianIcons.Delete, contentDescription = stringResource(R.string.action_delete), tint = style.alertRed)
            }
          }
        },
      )

      if (loading) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          CircularProgressIndicator(color = style.accent)
        }
      } else if (contact == null) {
        Column(
          modifier = Modifier.fillMaxSize().padding(24.dp),
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(stringResource(R.string.contacts_empty), color = style.textSecondary)
        }
      } else {
        val primaryNumber =
          contact.phones.firstOrNull { it.isPrimary }?.number ?: contact.phones.firstOrNull()?.number.orEmpty()

        LazyColumn(
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Header Card
          item {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                ContactAvatar(
                  name = contact.displayName,
                  photoUri = contact.photoUri,
                  size = 86.dp,
                  isFavorite = contact.isStarred,
                )
                Text(
                  text = contact.displayName,
                  style = MaterialTheme.typography.headlineMedium,
                  color = style.textPrimary,
                )
                if (contact.organization.isNotBlank() || contact.jobTitle.isNotBlank()) {
                  Text(
                    text = listOf(contact.jobTitle, contact.organization).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textSecondary,
                  )
                }

                // Quick Actions Row
                Row(
                  modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                  horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                  QuickActionCircle(
                    icon = ObsidianIcons.CallHandset,
                    label = stringResource(R.string.action_call),
                    enabled = primaryNumber.isNotBlank(),
                    tint = style.incomingGreen,
                    onClick = { mainViewModel.placeCall(primaryNumber) },
                  )
                  QuickActionCircle(
                    icon = ObsidianIcons.Message,
                    label = stringResource(R.string.action_message),
                    enabled = primaryNumber.isNotBlank(),
                    tint = style.accent,
                    onClick = { mainViewModel.openSystemSms(primaryNumber) },
                  )
                  QuickActionCircle(
                    icon = ObsidianIcons.QrCode,
                    label = "QR",
                    enabled = true,
                    tint = style.accent,
                    onClick = { onOpenQrForContact(contact.id) },
                  )
                  QuickActionCircle(
                    icon = ObsidianIcons.Share,
                    label = stringResource(R.string.action_share),
                    enabled = true,
                    tint = style.textPrimary,
                    onClick = {
                      val uri = toolsViewModel.createShareableVcfUri(contact)
                      if (uri != null) {
                        val send =
                          Intent(Intent.ACTION_SEND).apply {
                            type = "text/x-vcard"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                          }
                        context.startActivity(Intent.createChooser(send, contact.displayName))
                      }
                    },
                  )
                }
              }
            }
          }

          // Phone Numbers
          if (contact.phones.isNotEmpty()) {
            item {
              LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text(
                    text = stringResource(R.string.contact_numbers),
                    style = MaterialTheme.typography.labelLarge,
                    color = style.textSecondary,
                  )
                  contact.phones.forEach { phone ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = PhoneFormatter.formatDisplay(phone.number),
                          fontFamily = JetBrainsMonoFontFamily,
                          fontSize = 16.sp,
                          fontWeight = FontWeight.Medium,
                          color = style.textPrimary,
                        )
                        Text(
                          text =
                            if (phone.isPrimary) "${phone.typeLabel} · ${stringResource(R.string.contact_preferred)}"
                            else phone.typeLabel,
                          style = MaterialTheme.typography.bodyMedium,
                          color = if (phone.isPrimary) style.accent else style.textSecondary,
                        )
                      }
                      if (contact.phones.size > 1 && phone.dataId > 0L) {
                        IconButton(
                          onClick = {
                            mainViewModel.setPreferredPhone(phone.dataId) {
                              // Refresh detail state optimistically
                              detail =
                                contact.copy(
                                  phones =
                                    contact.phones.map { p -> p.copy(isPrimary = p.dataId == phone.dataId) },
                                )
                            }
                          },
                        ) {
                          Icon(
                            imageVector = if (phone.isPrimary) ObsidianIcons.StarFilled else ObsidianIcons.StarOutline,
                            contentDescription = stringResource(R.string.contact_preferred),
                            tint = if (phone.isPrimary) style.accent else style.textSecondary,
                          )
                        }
                      }
                      IconButton(
                        onClick = {
                          val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                          cm?.setPrimaryClip(ClipData.newPlainText("phone", phone.number))
                          mainViewModel.showMessage(context.getString(R.string.copied_to_clipboard))
                        },
                      ) {
                        Icon(ObsidianIcons.Copy, contentDescription = stringResource(R.string.action_copy), tint = style.textSecondary)
                      }
                      IconButton(onClick = { mainViewModel.placeCall(phone.number) }) {
                        Icon(ObsidianIcons.CallHandset, contentDescription = stringResource(R.string.action_call), tint = style.incomingGreen)
                      }
                    }
                  }
                }
              }
            }
          }

          // Emails, Organization & Address
          if (contact.emails.isNotEmpty() || contact.organization.isNotBlank() || contact.address.isNotBlank()) {
            item {
              LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  contact.emails.forEach { email ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      Icon(ObsidianIcons.Email, contentDescription = null, tint = style.accent, modifier = Modifier.size(18.dp))
                      Text(email, style = MaterialTheme.typography.bodyLarge, color = style.textPrimary)
                    }
                  }
                  if (contact.organization.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      Icon(ObsidianIcons.Business, contentDescription = null, tint = style.accent, modifier = Modifier.size(18.dp))
                      Text(
                        listOf(contact.organization, contact.jobTitle).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodyLarge,
                        color = style.textPrimary,
                      )
                    }
                  }
                  if (contact.address.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                      Icon(ObsidianIcons.LocationOn, contentDescription = null, tint = style.accent, modifier = Modifier.size(18.dp))
                      Text(contact.address, style = MaterialTheme.typography.bodyLarge, color = style.textPrimary)
                    }
                  }
                }
              }
            }
          }

          // Local Private Note (Excluded from VCF)
          item {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(ObsidianIcons.Lock, contentDescription = null, tint = style.accent, modifier = Modifier.size(16.dp))
                  Text(
                    text = stringResource(R.string.contact_private_note),
                    style = MaterialTheme.typography.labelLarge,
                    color = style.textPrimary,
                  )
                }
                OutlinedTextField(
                  value = noteText,
                  onValueChange = { noteText = it },
                  placeholder = {
                    Text(stringResource(R.string.contact_private_note_hint), color = style.textSecondary)
                  },
                  minLines = 2,
                  shape = RoundedCornerShape(14.dp),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = style.accent,
                      unfocusedBorderColor = style.glassEdge,
                      focusedTextColor = style.textPrimary,
                      unfocusedTextColor = style.textPrimary,
                    ),
                  modifier = Modifier.fillMaxWidth().testTag("contact_private_note_input"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                  Button(
                    onClick = {
                      mainViewModel.savePrivateNote(noteKey, noteText)
                      mainViewModel.showMessage(context.getString(R.string.action_save))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
                  ) {
                    Text(stringResource(R.string.action_save))
                  }
                }
              }
            }
          }

          // Follow-up Reminders
          item {
            LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(ObsidianIcons.Bell, contentDescription = null, tint = style.accent, modifier = Modifier.size(16.dp))
                    Text(
                      text = stringResource(R.string.contact_reminders),
                      style = MaterialTheme.typography.labelLarge,
                      color = style.textPrimary,
                    )
                  }
                  TextButton(onClick = { showReminderDialog = true }) {
                    Text(stringResource(R.string.contact_add_reminder), color = style.accent)
                  }
                }
                if (contactReminders.isEmpty()) {
                  Text(
                    text = stringResource(R.string.reminders_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textSecondary,
                  )
                } else {
                  contactReminders.forEach { rem ->
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = rem.note.ifBlank { dateFmt.format(Date(rem.dueAtMillis)) },
                          style = MaterialTheme.typography.bodyLarge,
                          color = if (rem.completed) style.textSecondary else style.textPrimary,
                        )
                        Text(
                          text = dateFmt.format(Date(rem.dueAtMillis)),
                          style = MaterialTheme.typography.labelSmall,
                          color = style.textSecondary,
                        )
                      }
                      TextButton(onClick = { mainViewModel.completeReminder(rem.id, !rem.completed) }) {
                        Text(
                          text = if (rem.completed) "Rouvrir" else stringResource(R.string.reminders_complete),
                          color = style.accent,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Call History for Contact
          if (contactHistory.isNotEmpty()) {
            item {
              Text(
                text = stringResource(R.string.contact_history),
                style = MaterialTheme.typography.labelLarge,
                color = style.textSecondary,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
              )
            }
            items(contactHistory, key = { "hist_${it.id}" }) { entry ->
              LiquidGlassSurface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DirectionIcon(entry.direction)
                    Text(dateFmt.format(Date(entry.timestampMillis)), style = MaterialTheme.typography.bodyMedium, color = style.textPrimary)
                  }
                  Text(
                    text = PhoneFormatter.formatDuration(entry.durationSeconds),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = style.textSecondary,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showEditDialog && contact != null) {
    ContactEditorDialog(
      initialDraft =
        ContactDraft(
          contactId = contact.id,
          firstName = contact.firstName,
          lastName = contact.lastName,
          phones = contact.phones,
          emails = contact.emails,
          organization = contact.organization,
          jobTitle = contact.jobTitle,
          address = contact.address,
        ),
      onDismiss = { showEditDialog = false },
      onSave = { draft ->
        mainViewModel.saveContact(draft) { savedId ->
          showEditDialog = false
          // Reload detail asynchronously
          mainViewModel.refreshAll()
        }
      },
    )
  }

  if (showDeleteConfirm && contact != null) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text(stringResource(R.string.action_delete)) },
      text = { Text(stringResource(R.string.contact_delete_confirm)) },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            mainViewModel.deleteContact(contact.id) { onBack() }
          },
          colors = ButtonDefaults.buttonColors(containerColor = style.alertRed, contentColor = style.background),
        ) {
          Text(stringResource(R.string.action_delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }

  if (showReminderDialog && contact != null) {
    QuickReminderDialog(
      contactName = contact.displayName,
      phoneNumber = contact.phones.firstOrNull()?.number.orEmpty(),
      onDismiss = { showReminderDialog = false },
      onSave = { note, dueMillis ->
        mainViewModel.createReminder(
          contactName = contact.displayName,
          phoneNumber = contact.phones.firstOrNull()?.number.orEmpty(),
          lookupKey = contact.lookupKey,
          note = note,
          dueAtMillis = dueMillis,
        )
        showReminderDialog = false
      },
    )
  }
}

@Composable
private fun QuickActionCircle(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  tint: androidx.compose.ui.graphics.Color,
  onClick: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Surface(
      modifier =
        Modifier.size(50.dp)
          .clip(CircleShape)
          .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier),
      shape = CircleShape,
      color = style.blackSurface,
      border = BorderStroke(1.dp, style.glassEdge),
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = if (enabled) tint else style.textSecondary.copy(alpha = 0.4f),
          modifier = Modifier.size(20.dp),
        )
      }
    }
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = style.textSecondary)
  }
}
