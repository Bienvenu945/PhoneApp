package com.example.ui.screens

import android.content.Intent
import android.provider.ContactsContract
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContactDraft
import com.example.data.model.ContactPhone
import com.example.domain.PhoneFormatter
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.LocalObsidianStyle

@Composable
fun ContactEditorDialog(
  initialDraft: ContactDraft,
  onDismiss: () -> Unit,
  onSave: (ContactDraft) -> Unit,
) {
  val style = LocalObsidianStyle.current
  val context = LocalContext.current
  var firstName by remember { mutableStateOf(initialDraft.firstName) }
  var lastName by remember { mutableStateOf(initialDraft.lastName) }
  val phones =
    remember {
      mutableStateListOf<ContactPhone>().apply {
        if (initialDraft.phones.isEmpty()) add(ContactPhone(number = "", normalizedNumber = ""))
        else addAll(initialDraft.phones)
      }
    }
  var email by remember { mutableStateOf(initialDraft.emails.firstOrNull().orEmpty()) }
  var organization by remember { mutableStateOf(initialDraft.organization) }
  var jobTitle by remember { mutableStateOf(initialDraft.jobTitle) }
  var address by remember { mutableStateOf(initialDraft.address) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text =
            if (initialDraft.contactId == null) stringResource(R.string.contacts_new)
            else stringResource(R.string.action_edit),
          style = MaterialTheme.typography.titleLarge,
        )
        TextButton(
          onClick = {
            val intent =
              Intent(Intent.ACTION_INSERT).apply {
                type = ContactsContract.RawContacts.CONTENT_TYPE
                val firstPhone = phones.firstOrNull { it.number.isNotBlank() }?.number
                if (!firstPhone.isNullOrBlank()) putExtra(ContactsContract.Intents.Insert.PHONE, firstPhone)
                val full = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
                if (full.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NAME, full)
              }
            runCatching { context.startActivity(intent) }
          },
        ) {
          Icon(ObsidianIcons.OpenInNew, contentDescription = null, tint = style.accent)
          Spacer(Modifier.width(4.dp))
          Text(stringResource(R.string.contact_system_editor), color = style.accent)
        }
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = firstName,
          onValueChange = { firstName = it },
          label = { Text(stringResource(R.string.contact_first_name)) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = lastName,
          onValueChange = { lastName = it },
          label = { Text(stringResource(R.string.contact_last_name)) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        phones.forEachIndexed { idx, phone ->
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = phone.number,
              onValueChange = { updated ->
                phones[idx] =
                  phone.copy(
                    number = updated,
                    normalizedNumber = PhoneFormatter.normalizeNumber(updated),
                  )
              },
              label = { Text("${stringResource(R.string.contact_phone_label)} ${idx + 1}") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f),
            )
            if (phones.size > 1) {
              IconButton(onClick = { phones.removeAt(idx) }) {
                Icon(ObsidianIcons.Delete, contentDescription = stringResource(R.string.action_delete), tint = style.alertRed)
              }
            }
          }
        }

        TextButton(
          onClick = { phones.add(ContactPhone(number = "", normalizedNumber = "")) },
          modifier = Modifier.padding(top = 2.dp),
        ) {
          Icon(ObsidianIcons.Add, contentDescription = null, tint = style.accent)
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.contact_add_number), color = style.accent)
        }

        OutlinedTextField(
          value = email,
          onValueChange = { email = it },
          label = { Text(stringResource(R.string.contact_email_label)) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = organization,
          onValueChange = { organization = it },
          label = { Text(stringResource(R.string.contact_organization)) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = jobTitle,
          onValueChange = { jobTitle = it },
          label = { Text(stringResource(R.string.contact_org_label)) },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = address,
          onValueChange = { address = it },
          label = { Text(stringResource(R.string.contact_addr_label)) },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(
            ContactDraft(
              contactId = initialDraft.contactId,
              firstName = firstName,
              lastName = lastName,
              phones = phones.filter { it.number.isNotBlank() },
              emails = if (email.isNotBlank()) listOf(email.trim()) else emptyList(),
              organization = organization,
              jobTitle = jobTitle,
              address = address,
            ),
          )
        },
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
