package com.example.ui.viewmodel

import android.app.Application
import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ObsidianAppContainer
import com.example.data.local.LocalSnapshot
import com.example.data.model.ContactDetail
import com.example.data.model.ContactDraft
import com.example.data.model.DuplicateCluster
import com.example.data.model.MergeSelection
import com.example.data.model.VCardContact
import com.example.domain.BackupCodec
import com.example.domain.DuplicateDetector
import com.example.domain.ObsidianBackupBundle
import com.example.domain.QrCodec
import com.example.domain.VcfCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class ToolsViewModel(application: Application) : AndroidViewModel(application) {
  private val container = ObsidianAppContainer.get(application)
  private val contactsRepo = container.contactsRepository
  private val localRepo = container.localRepository
  private val settingsRepo = container.settingsRepository

  private val _duplicates = MutableStateFlow<List<DuplicateCluster>>(emptyList())
  val duplicates: StateFlow<List<DuplicateCluster>> = _duplicates

  private val _isScanningDuplicates = MutableStateFlow(false)
  val isScanningDuplicates: StateFlow<Boolean> = _isScanningDuplicates

  private val _pendingVcfImport = MutableStateFlow<List<VCardContact>>(emptyList())
  val pendingVcfImport: StateFlow<List<VCardContact>> = _pendingVcfImport

  private val _pendingBackupImport = MutableStateFlow<ObsidianBackupBundle?>(null)
  val pendingBackupImport: StateFlow<ObsidianBackupBundle?> = _pendingBackupImport

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage

  private val _allContactDetails = MutableStateFlow<List<ContactDetail>>(emptyList())
  val allContactDetails: StateFlow<List<ContactDetail>> = _allContactDetails

  fun loadContactDetails() {
    viewModelScope.launch {
      _allContactDetails.value = contactsRepo.loadAllContactDetails()
    }
  }

  fun scanDuplicates() {
    viewModelScope.launch {
      _isScanningDuplicates.value = true
      val details = contactsRepo.loadAllContactDetails()
      _allContactDetails.value = details
      _duplicates.value = withContext(Dispatchers.Default) { DuplicateDetector.detectDuplicates(details) }
      _isScanningDuplicates.value = false
    }
  }

  fun mergeCluster(
    cluster: DuplicateCluster,
    selection: MergeSelection,
    onMerged: () -> Unit,
  ) {
    viewModelScope.launch {
      val primaryId = cluster.contacts.first().id
      val secondaryIds = cluster.contacts.drop(1).map { it.id }
      contactsRepo
        .mergeContacts(primaryId, secondaryIds, selection)
        .onSuccess {
          _statusMessage.value = "Fiches fusionnées"
          scanDuplicates()
          onMerged()
        }
        .onFailure { err ->
          _statusMessage.value = err.localizedMessage ?: "Échec de la fusion"
        }
    }
  }

  suspend fun exportVcfToUri(resolver: ContentResolver, uri: Uri, selectedIds: Set<Long>? = null): Boolean =
    withContext(Dispatchers.IO) {
      val allDetails = contactsRepo.loadAllContactDetails()
      val targets =
        if (selectedIds.isNullOrEmpty()) allDetails else allDetails.filter { it.id in selectedIds }
      val content = VcfCodec.encodeList(targets)
      runCatching {
        resolver.openOutputStream(uri)?.use { out ->
          out.write(content.toByteArray(Charsets.UTF_8))
        }
        _statusMessage.value = "${targets.size} contact(s) exporté(s) en VCF"
        true
      }.getOrElse {
        _statusMessage.value = "Erreur d’export VCF"
        false
      }
    }

  fun parseVcfFromUri(resolver: ContentResolver, uri: Uri) {
    viewModelScope.launch(Dispatchers.IO) {
      val raw =
        runCatching {
          resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull().orEmpty()
      val parsed = VcfCodec.parse(raw)
      if (parsed.isEmpty()) {
        _statusMessage.value = "Aucun contact valide trouvé dans ce fichier VCF"
      } else {
        _pendingVcfImport.value = parsed
      }
    }
  }

  fun parseVcfText(rawVcf: String) {
    val parsed = VcfCodec.parse(rawVcf)
    if (parsed.isEmpty()) {
      _statusMessage.value = "QR code non reconnu comme fiche vCard"
    } else {
      _pendingVcfImport.value = parsed
    }
  }

  fun confirmVcfImport(onImported: () -> Unit) {
    val cards = _pendingVcfImport.value
    if (cards.isEmpty()) return
    viewModelScope.launch {
      var importedCount = 0
      for (card in cards) {
        val result =
          contactsRepo.saveContact(
            ContactDraft(
              firstName = card.firstName.ifBlank { card.fullName },
              lastName = card.lastName,
              phones = card.phones,
              emails = card.emails,
              organization = card.organization,
              jobTitle = card.jobTitle,
              address = card.address,
            ),
          )
        if (result.isSuccess) importedCount++
      }
      _pendingVcfImport.value = emptyList()
      _statusMessage.value = "$importedCount contact(s) importé(s)"
      onImported()
    }
  }

  fun cancelVcfImport() {
    _pendingVcfImport.value = emptyList()
  }

  suspend fun exportBackupToUri(resolver: ContentResolver, uri: Uri): Boolean =
    withContext(Dispatchers.IO) {
      val snapshot = localRepo.exportSnapshot()
      val settings = settingsRepo.getOnce()
      val bundle =
        ObsidianBackupBundle(
          schemaVersion = BackupCodec.CURRENT_VERSION,
          exportedAtMillis = System.currentTimeMillis(),
          notes = snapshot.notes,
          reminders = snapshot.reminders,
          favoriteOrders = snapshot.favoriteOrders,
          spamEntries = snapshot.spamEntries,
          settings = settings,
        )
      val json = BackupCodec.encode(bundle)
      runCatching {
        resolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        _statusMessage.value = "Sauvegarde privée exportée"
        true
      }.getOrElse {
        _statusMessage.value = "Erreur lors de l’export de sauvegarde"
        false
      }
    }

  fun parseBackupFromUri(resolver: ContentResolver, uri: Uri) {
    viewModelScope.launch(Dispatchers.IO) {
      val raw =
        runCatching {
          resolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull().orEmpty()
      BackupCodec
        .decode(raw)
        .onSuccess { _pendingBackupImport.value = it }
        .onFailure { _statusMessage.value = it.localizedMessage ?: "Sauvegarde invalide" }
    }
  }

  fun confirmBackupRestore(onRestored: () -> Unit) {
    val bundle = _pendingBackupImport.value ?: return
    viewModelScope.launch {
      localRepo.restoreSnapshot(
        LocalSnapshot(
          notes = bundle.notes,
          reminders = bundle.reminders,
          favoriteOrders = bundle.favoriteOrders,
          spamEntries = bundle.spamEntries,
        ),
      )
      settingsRepo.update { bundle.settings }
      _pendingBackupImport.value = null
      _statusMessage.value = "Sauvegarde restaurée"
      onRestored()
    }
  }

  fun cancelBackupRestore() {
    _pendingBackupImport.value = null
  }

  fun createShareableQrUri(bitmap: Bitmap): Uri? {
    val ctx = getApplication<Application>()
    val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(dir, "obsidian_vcard_qr.png")
    return runCatching {
      FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
      }
      FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", outFile)
    }.getOrNull()
  }

  fun createShareableVcfUri(contact: ContactDetail): Uri? {
    val ctx = getApplication<Application>()
    val dir = File(ctx.cacheDir, "exports").apply { mkdirs() }
    val safeName = contact.displayName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "contact" }
    val outFile = File(dir, "$safeName.vcf")
    val vcf = VcfCodec.encodeContact(contact)
    return runCatching {
      outFile.writeText(vcf, Charsets.UTF_8)
      FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", outFile)
    }.getOrNull()
  }

  fun buildQrBitmap(
    contact: ContactDetail,
    includePhones: Boolean,
    includeEmails: Boolean,
    includeOrg: Boolean,
    includeAddress: Boolean,
  ): Bitmap {
    val vcf =
      VcfCodec.encodeContact(
        contact = contact,
        includePhones = includePhones,
        includeEmails = includeEmails,
        includeOrganization = includeOrg,
        includeAddress = includeAddress,
      )
    return QrCodec.generateQrBitmap(vcf)
  }

  fun clearStatus() {
    _statusMessage.value = null
  }
}
