package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.ContactDetail
import com.example.data.model.DuplicateCluster
import com.example.data.model.DuplicateConfidence
import com.example.data.model.MergeSelection
import com.example.ui.components.EmptyGlassState
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.ObsidianTopBar
import com.example.ui.icons.ObsidianIcons
import com.example.ui.theme.LocalObsidianStyle
import com.example.ui.theme.ObsidianTokens
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ToolsViewModel
import kotlinx.coroutines.launch

@Composable
fun ContactManagementScreen(
  mainViewModel: MainViewModel,
  toolsViewModel: ToolsViewModel,
  initialQrContactId: Long? = null,
  onBack: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var selectedTab by remember { mutableIntStateOf(if (initialQrContactId != null) 2 else 0) }
  val duplicates by toolsViewModel.duplicates.collectAsStateWithLifecycle()
  val isScanning by toolsViewModel.isScanningDuplicates.collectAsStateWithLifecycle()
  val allDetails by toolsViewModel.allContactDetails.collectAsStateWithLifecycle()
  val pendingVcf by toolsViewModel.pendingVcfImport.collectAsStateWithLifecycle()
  val pendingBackup by toolsViewModel.pendingBackupImport.collectAsStateWithLifecycle()
  val statusMessage by toolsViewModel.statusMessage.collectAsStateWithLifecycle()

  var mergeTarget by remember { mutableStateOf<DuplicateCluster?>(null) }
  var showQrScanner by remember { mutableStateOf(false) }

  LaunchedEffect(Unit) {
    toolsViewModel.loadContactDetails()
  }

  LaunchedEffect(statusMessage) {
    statusMessage?.let {
      mainViewModel.showMessage(it)
      toolsViewModel.clearStatus()
    }
  }

  val exportVcfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/x-vcard")) { uri ->
      if (uri != null) {
        scope.launch { toolsViewModel.exportVcfToUri(context.contentResolver, uri) }
      }
    }
  val importVcfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) toolsViewModel.parseVcfFromUri(context.contentResolver, uri)
    }
  val exportBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        scope.launch { toolsViewModel.exportBackupToUri(context.contentResolver, uri) }
      }
    }
  val importBackupLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) toolsViewModel.parseBackupFromUri(context.contentResolver, uri)
    }

  Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 700.dp)) {
      ObsidianTopBar(title = stringResource(R.string.tools_contacts_mgmt), onBack = onBack)

      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        LiquidGlassPill(
          selected = selectedTab == 0,
          label = stringResource(R.string.mgmt_tab_duplicates),
          onClick = { selectedTab = 0 },
        )
        LiquidGlassPill(
          selected = selectedTab == 1,
          label = stringResource(R.string.mgmt_tab_vcf),
          onClick = { selectedTab = 1 },
        )
        LiquidGlassPill(
          selected = selectedTab == 2,
          label = stringResource(R.string.mgmt_tab_qr),
          onClick = { selectedTab = 2 },
        )
      }

      when (selectedTab) {
        0 -> {
          // Duplicates Tab
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Button(
                onClick = { toolsViewModel.scanDuplicates() },
                colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
                modifier = Modifier.fillMaxWidth().testTag("mgmt_scan_duplicates_btn"),
              ) {
                Icon(ObsidianIcons.CompareArrows, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.mgmt_scan_duplicates))
              }
            }
            if (isScanning) {
              item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator(color = style.accent)
                }
              }
            } else if (duplicates.isEmpty()) {
              item {
                EmptyGlassState(
                  icon = ObsidianIcons.CompareArrows,
                  title = stringResource(R.string.mgmt_no_duplicates),
                )
              }
            } else {
              items(duplicates, key = { it.id }) { cluster ->
                LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                      text =
                        if (cluster.confidence == DuplicateConfidence.EXACT_NUMBER) "Doublon exact · ${cluster.reason}"
                        else "Doublon probable · ${cluster.reason}",
                      style = MaterialTheme.typography.titleMedium,
                      color = style.accent,
                    )
                    cluster.contacts.forEach { c ->
                      Text(
                        text = "• ${c.displayName} (${c.phones.joinToString { it.number }})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = style.textPrimary,
                      )
                    }
                    OutlinedButton(onClick = { mergeTarget = cluster }) {
                      Text(stringResource(R.string.mgmt_merge_preview), color = style.accent)
                    }
                  }
                }
              }
            }
          }
        }

        1 -> {
          // VCF & Backup Tab
          LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("vCard (.vcf)", style = MaterialTheme.typography.titleMedium, color = style.textPrimary)
                  Text(
                    "Export standard RFC 3.0. Les notes privées locales ne sont jamais incluses dans les fichiers VCF.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textSecondary,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                      onClick = { exportVcfLauncher.launch("obsidian_contacts.vcf") },
                      colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(ObsidianIcons.Upload, contentDescription = null)
                      Spacer(Modifier.width(6.dp))
                      Text(stringResource(R.string.mgmt_export_vcf))
                    }
                    OutlinedButton(
                      onClick = { importVcfLauncher.launch(arrayOf("text/x-vcard", "text/vcard", "*/*")) },
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(ObsidianIcons.Download, contentDescription = null, tint = style.textPrimary)
                      Spacer(Modifier.width(6.dp))
                      Text(stringResource(R.string.mgmt_import_vcf), color = style.textPrimary)
                    }
                  }
                }
              }
            }

            item {
              LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("Sauvegarde Obsidian (.json)", style = MaterialTheme.typography.titleMedium, color = style.textPrimary)
                  Text(
                    stringResource(R.string.mgmt_backup_privacy_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = style.textSecondary,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                      onClick = { exportBackupLauncher.launch("obsidian_backup.json") },
                      colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(ObsidianIcons.Upload, contentDescription = null)
                      Spacer(Modifier.width(6.dp))
                      Text(stringResource(R.string.mgmt_export_backup))
                    }
                    OutlinedButton(
                      onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                      modifier = Modifier.weight(1f),
                    ) {
                      Icon(ObsidianIcons.Download, contentDescription = null, tint = style.textPrimary)
                      Spacer(Modifier.width(6.dp))
                      Text(stringResource(R.string.mgmt_import_backup), color = style.textPrimary)
                    }
                  }
                }
              }
            }
          }
        }

        else -> {
          // QR Code Tab
          QrToolsTab(
            contacts = allDetails,
            initialContactId = initialQrContactId,
            toolsViewModel = toolsViewModel,
            onOpenScanner = { showQrScanner = true },
          )
        }
      }
    }
  }

  mergeTarget?.let { cluster ->
    MergePreviewDialog(
      cluster = cluster,
      onDismiss = { mergeTarget = null },
      onConfirm = { selection ->
        toolsViewModel.mergeCluster(cluster, selection) {
          mergeTarget = null
          mainViewModel.refreshAll()
        }
      },
    )
  }

  if (pendingVcf.isNotEmpty()) {
    AlertDialog(
      onDismissRequest = { toolsViewModel.cancelVcfImport() },
      title = { Text("${pendingVcf.size} contact(s) détecté(s)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          pendingVcf.take(8).forEach { card ->
            Text("• ${card.fullName} (${card.phones.firstOrNull()?.number.orEmpty()})")
          }
          if (pendingVcf.size > 8) Text("… +${pendingVcf.size - 8} autres")
        }
      },
      confirmButton = {
        Button(
          onClick = {
            toolsViewModel.confirmVcfImport { mainViewModel.refreshAll() }
          },
        ) {
          Text(stringResource(R.string.action_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { toolsViewModel.cancelVcfImport() }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }

  pendingBackup?.let { bundle ->
    AlertDialog(
      onDismissRequest = { toolsViewModel.cancelBackupRestore() },
      title = { Text("Restaurer la sauvegarde v${bundle.schemaVersion}") },
      text = {
        Text(
          "Contenu validé :\n• ${bundle.notes.size} note(s) locale(s)\n• ${bundle.reminders.size} rappel(s)\n• ${bundle.spamEntries.size} numéro(s) indésirable(s)\n• Préférences d’apparence",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            toolsViewModel.confirmBackupRestore { mainViewModel.refreshAll() }
          },
        ) {
          Text(stringResource(R.string.action_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { toolsViewModel.cancelBackupRestore() }) { Text(stringResource(R.string.action_cancel)) }
      },
    )
  }

  if (showQrScanner) {
    QrScannerDialog(
      onDismiss = { showQrScanner = false },
      onQrDecoded = { text ->
        showQrScanner = false
        toolsViewModel.parseVcfText(text)
      },
      onOpenSettings = { mainViewModel.openAppSettings() },
    )
  }
}

@Composable
private fun QrToolsTab(
  contacts: List<ContactDetail>,
  initialContactId: Long?,
  toolsViewModel: ToolsViewModel,
  onOpenScanner: () -> Unit,
) {
  val style = LocalObsidianStyle.current
  val context = LocalContext.current
  var selectedContact by remember(contacts, initialContactId) {
    mutableStateOf(
      contacts.firstOrNull { it.id == initialContactId } ?: contacts.firstOrNull(),
    )
  }
  var includePhones by remember { mutableStateOf(true) }
  var includeEmails by remember { mutableStateOf(true) }
  var includeOrg by remember { mutableStateOf(true) }
  var includeAddress by remember { mutableStateOf(false) }

  LazyColumn(
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      OutlinedButton(onClick = onOpenScanner, modifier = Modifier.fillMaxWidth()) {
        Icon(ObsidianIcons.QrScanner, contentDescription = null, tint = style.accent)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.mgmt_qr_scan), color = style.accent)
      }
    }

    if (selectedContact == null) {
      item {
        EmptyGlassState(
          icon = ObsidianIcons.QrCode,
          title = stringResource(R.string.contacts_empty),
        )
      }
    } else {
      val contact = selectedContact!!
      item {
        val bitmap =
          remember(contact.id, includePhones, includeEmails, includeOrg, includeAddress) {
            toolsViewModel.buildQrBitmap(contact, includePhones, includeEmails, includeOrg, includeAddress)
          }
        LiquidGlassSurface(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(contact.displayName, style = MaterialTheme.typography.titleLarge, color = style.textPrimary)
            Box(
              modifier =
                Modifier.size(220.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .background(ObsidianTokens.IceWhite)
                  .padding(10.dp),
            ) {
              Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "QR vCard ${contact.displayName}",
                modifier = Modifier.fillMaxSize(),
              )
            }
            FieldToggleRow(stringResource(R.string.contact_numbers), includePhones) { includePhones = it }
            FieldToggleRow(stringResource(R.string.contact_emails), includeEmails) { includeEmails = it }
            FieldToggleRow(stringResource(R.string.contact_organization), includeOrg) { includeOrg = it }
            FieldToggleRow(stringResource(R.string.contact_address), includeAddress) { includeAddress = it }

            Button(
              onClick = {
                val uri = toolsViewModel.createShareableQrUri(bitmap)
                if (uri != null) {
                  val intent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "image/png"
                      putExtra(Intent.EXTRA_STREAM, uri)
                      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                  context.startActivity(Intent.createChooser(intent, contact.displayName))
                }
              },
              colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.background),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(ObsidianIcons.Share, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text(stringResource(R.string.action_share))
            }
          }
        }
      }

      items(contacts.take(20), key = { "qr_${it.id}" }) { c ->
        LiquidGlassPill(
          selected = c.id == contact.id,
          label = c.displayName,
          onClick = { selectedContact = c },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}

@Composable
private fun FieldToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = LocalObsidianStyle.current.textPrimary)
    Checkbox(checked = checked, onCheckedChange = onCheckedChange)
  }
}

@Composable
private fun MergePreviewDialog(
  cluster: DuplicateCluster,
  onDismiss: () -> Unit,
  onConfirm: (MergeSelection) -> Unit,
) {
  val primary = cluster.contacts.first()
  val allPhones = cluster.contacts.flatMap { it.phones }.distinctBy { it.normalizedNumber to it.number }
  val allEmails = cluster.contacts.flatMap { it.emails }.distinct()
  val selectedPhones = remember { mutableStateOf(allPhones) }
  val keepOrg = remember { mutableStateOf(cluster.contacts.firstNotNullOfOrNull { it.organization.takeIf { s -> s.isNotBlank() } }.orEmpty()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.mgmt_merge_preview)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Nom conservé : ${primary.displayName}")
        Text("Numéros fusionnés : ${selectedPhones.value.joinToString { it.number }}")
        if (allEmails.isNotEmpty()) Text("E-mails : ${allEmails.joinToString()}")
        if (keepOrg.value.isNotBlank()) Text("Organisation : ${keepOrg.value}")
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(
            MergeSelection(
              firstName = primary.firstName.ifBlank { primary.displayName },
              lastName = primary.lastName,
              phones = selectedPhones.value,
              emails = allEmails,
              organization = keepOrg.value,
              jobTitle = primary.jobTitle,
              address = cluster.contacts.firstNotNullOfOrNull { it.address.takeIf { s -> s.isNotBlank() } }.orEmpty(),
              keepStarred = cluster.contacts.any { it.isStarred },
            ),
          )
        },
      ) {
        Text(stringResource(R.string.mgmt_merge_confirm))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
    },
  )
}
