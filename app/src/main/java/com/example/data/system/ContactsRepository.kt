package com.example.data.system

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.data.model.ContactDetail
import com.example.data.model.ContactDraft
import com.example.data.model.ContactPhone
import com.example.data.model.ContactSummary
import com.example.data.model.MergeSelection
import com.example.domain.PhoneFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ContactsRepository(private val context: Context) {

  fun hasReadPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
      PackageManager.PERMISSION_GRANTED

  fun hasWritePermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CONTACTS) ==
      PackageManager.PERMISSION_GRANTED

  suspend fun loadAllContacts(): List<ContactSummary> =
    withContext(Dispatchers.IO) {
      if (!hasReadPermission()) return@withContext emptyList()
      val resolver = context.contentResolver

      val phoneMap = mutableMapOf<Long, MutableList<ContactPhone>>()
      val phoneProjection =
        arrayOf(
          ContactsContract.CommonDataKinds.Phone._ID,
          ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
          ContactsContract.CommonDataKinds.Phone.NUMBER,
          ContactsContract.CommonDataKinds.Phone.TYPE,
          ContactsContract.CommonDataKinds.Phone.LABEL,
          ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY,
        )
      resolver
        .query(
          ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
          phoneProjection,
          null,
          null,
          null,
        )
        ?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
          val cidCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
          val numCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
          val typeCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.TYPE)
          val labelCol = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.LABEL)
          val primCol =
            cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY)

          while (cursor.moveToNext()) {
            val contactId = cursor.getLong(cidCol)
            val number = cursor.getString(numCol)?.trim().orEmpty()
            if (number.isBlank()) continue
            val typeCode = cursor.getInt(typeCol)
            val customLabel = cursor.getString(labelCol)
            val label =
              ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                  context.resources,
                  typeCode,
                  customLabel,
                )
                .toString()
            val list = phoneMap.getOrPut(contactId) { mutableListOf() }
            val normalized = PhoneFormatter.normalizeNumber(number)
            if (list.none { it.normalizedNumber == normalized && it.number == number }) {
              list +=
                ContactPhone(
                  dataId = cursor.getLong(idCol),
                  number = number,
                  normalizedNumber = normalized,
                  typeLabel = label,
                  typeCode = typeCode,
                  isPrimary = cursor.getInt(primCol) != 0,
                )
            }
          }
        }

      val contacts = mutableListOf<ContactSummary>()
      val contactProjection =
        arrayOf(
          ContactsContract.Contacts._ID,
          ContactsContract.Contacts.LOOKUP_KEY,
          ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
          ContactsContract.Contacts.PHOTO_THUMBNAIL_URI,
          ContactsContract.Contacts.STARRED,
          ContactsContract.Contacts.TIMES_CONTACTED,
          ContactsContract.Contacts.LAST_TIME_CONTACTED,
        )
      resolver
        .query(
          ContactsContract.Contacts.CONTENT_URI,
          contactProjection,
          null,
          null,
          "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC",
        )
        ?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID)
          val keyCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LOOKUP_KEY)
          val nameCol =
            cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
          val photoCol =
            cursor.getColumnIndexOrThrow(ContactsContract.Contacts.PHOTO_THUMBNAIL_URI)
          val starCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.STARRED)
          val timesCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.TIMES_CONTACTED)
          val lastCol = cursor.getColumnIndexOrThrow(ContactsContract.Contacts.LAST_TIME_CONTACTED)

          while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            val name = cursor.getString(nameCol)?.trim().orEmpty()
            val phones = phoneMap[id].orEmpty()
            if (name.isBlank() && phones.isEmpty()) continue
            contacts +=
              ContactSummary(
                id = id,
                lookupKey = cursor.getString(keyCol).orEmpty(),
                displayName = name.ifBlank { phones.firstOrNull()?.number.orEmpty() },
                photoUri = cursor.getString(photoCol),
                phones = phones,
                isStarred = cursor.getInt(starCol) != 0,
                timesContacted = cursor.getInt(timesCol),
                lastTimeContacted = cursor.getLong(lastCol),
              )
          }
        }
      contacts
    }

  suspend fun loadContactDetail(contactId: Long): ContactDetail? =
    withContext(Dispatchers.IO) {
      if (!hasReadPermission()) return@withContext null
      val resolver = context.contentResolver

      var lookupKey = ""
      var displayName = ""
      var photoUri: String? = null
      var starred = false

      resolver
        .query(
          ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId),
          arrayOf(
            ContactsContract.Contacts.LOOKUP_KEY,
            ContactsContract.Contacts.DISPLAY_NAME_PRIMARY,
            ContactsContract.Contacts.PHOTO_URI,
            ContactsContract.Contacts.STARRED,
          ),
          null,
          null,
          null,
        )
        ?.use { c ->
          if (c.moveToFirst()) {
            lookupKey = c.getString(0).orEmpty()
            displayName = c.getString(1).orEmpty()
            photoUri = c.getString(2)
            starred = c.getInt(3) != 0
          } else {
            return@withContext null
          }
        } ?: return@withContext null

      var firstName = ""
      var lastName = ""
      val phones = mutableListOf<ContactPhone>()
      val emails = mutableListOf<String>()
      var org = ""
      var title = ""
      var address = ""

      resolver
        .query(
          ContactsContract.Data.CONTENT_URI,
          null,
          "${ContactsContract.Data.CONTACT_ID} = ?",
          arrayOf(contactId.toString()),
          null,
        )
        ?.use { c ->
          val idIdx = c.getColumnIndexOrThrow(ContactsContract.Data._ID)
          val mimeIdx = c.getColumnIndexOrThrow(ContactsContract.Data.MIMETYPE)
          val data1Idx = c.getColumnIndex(ContactsContract.Data.DATA1)
          val data2Idx = c.getColumnIndex(ContactsContract.Data.DATA2)
          val data3Idx = c.getColumnIndex(ContactsContract.Data.DATA3)
          val data4Idx = c.getColumnIndex(ContactsContract.Data.DATA4)
          val primIdx = c.getColumnIndex(ContactsContract.Data.IS_SUPER_PRIMARY)

          while (c.moveToNext()) {
            val mime = c.getString(mimeIdx) ?: continue
            when (mime) {
              ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE -> {
                if (firstName.isBlank() && data2Idx >= 0) firstName = c.getString(data2Idx).orEmpty()
                if (lastName.isBlank() && data3Idx >= 0) lastName = c.getString(data3Idx).orEmpty()
              }
              ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                val number = if (data1Idx >= 0) c.getString(data1Idx)?.trim().orEmpty() else ""
                if (number.isNotBlank()) {
                  val typeCode =
                    if (data2Idx >= 0) c.getInt(data2Idx)
                    else ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                  val custom = if (data3Idx >= 0) c.getString(data3Idx) else null
                  val label =
                    ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                        context.resources,
                        typeCode,
                        custom,
                      )
                      .toString()
                  val isPrim = primIdx >= 0 && c.getInt(primIdx) != 0
                  phones +=
                    ContactPhone(
                      dataId = c.getLong(idIdx),
                      number = number,
                      normalizedNumber = PhoneFormatter.normalizeNumber(number),
                      typeLabel = label,
                      typeCode = typeCode,
                      isPrimary = isPrim,
                    )
                }
              }
              ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE -> {
                val mail = if (data1Idx >= 0) c.getString(data1Idx)?.trim().orEmpty() else ""
                if (mail.isNotBlank() && mail !in emails) emails += mail
              }
              ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE -> {
                if (org.isBlank() && data1Idx >= 0) org = c.getString(data1Idx).orEmpty()
                if (title.isBlank() && data4Idx >= 0) title = c.getString(data4Idx).orEmpty()
              }
              ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE -> {
                if (address.isBlank() && data1Idx >= 0) address = c.getString(data1Idx).orEmpty()
              }
            }
          }
        }

      ContactDetail(
        id = contactId,
        lookupKey = lookupKey,
        firstName = firstName,
        lastName = lastName,
        displayName = displayName.ifBlank { phones.firstOrNull()?.number.orEmpty() },
        photoUri = photoUri,
        phones = phones.distinctBy { it.normalizedNumber to it.number },
        emails = emails,
        organization = org,
        jobTitle = title,
        address = address,
        isStarred = starred,
      )
    }

  suspend fun loadAllContactDetails(): List<ContactDetail> =
    withContext(Dispatchers.IO) {
      loadAllContacts().mapNotNull { loadContactDetail(it.id) }
    }

  suspend fun setStarred(contactId: Long, starred: Boolean): Boolean =
    withContext(Dispatchers.IO) {
      if (!hasWritePermission()) return@withContext false
      val values = ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0) }
      context.contentResolver.update(
        ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId),
        values,
        null,
        null,
      ) > 0
    }

  suspend fun setPreferredPhone(dataId: Long): Boolean =
    withContext(Dispatchers.IO) {
      if (!hasWritePermission() || dataId <= 0L) return@withContext false
      val values =
        ContentValues().apply {
          put(ContactsContract.Data.IS_PRIMARY, 1)
          put(ContactsContract.Data.IS_SUPER_PRIMARY, 1)
        }
      context.contentResolver.update(
        ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, dataId),
        values,
        null,
        null,
      ) > 0
    }

  suspend fun saveContact(draft: ContactDraft): Result<Long> =
    withContext(Dispatchers.IO) {
      if (!hasWritePermission()) {
        return@withContext Result.failure(SecurityException("Permission WRITE_CONTACTS requise"))
      }
      runCatching {
        if (draft.contactId == null) {
          insertNewContact(draft)
        } else {
          updateExistingContact(draft.contactId, draft)
          draft.contactId
        }
      }
    }

  private fun insertNewContact(draft: ContactDraft): Long {
    val ops = ArrayList<ContentProviderOperation>()
    ops +=
      ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
        .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, null)
        .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, null)
        .build()

    val fullName =
      listOf(draft.firstName.trim(), draft.lastName.trim())
        .filter { it.isNotBlank() }
        .joinToString(" ")
    if (fullName.isNotBlank()) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
          )
          .withValue(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, draft.firstName.trim())
          .withValue(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, draft.lastName.trim())
          .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, fullName)
          .build()
    }

    for (phone in draft.phones.filter { it.number.isNotBlank() }) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
          )
          .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone.number.trim())
          .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, phone.typeCode)
          .withValue(ContactsContract.Data.IS_SUPER_PRIMARY, if (phone.isPrimary) 1 else 0)
          .build()
    }

    for (email in draft.emails.filter { it.isNotBlank() }) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
          )
          .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, email.trim())
          .withValue(
            ContactsContract.CommonDataKinds.Email.TYPE,
            ContactsContract.CommonDataKinds.Email.TYPE_OTHER,
          )
          .build()
    }

    if (draft.organization.isNotBlank() || draft.jobTitle.isNotBlank()) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
          )
          .withValue(ContactsContract.CommonDataKinds.Organization.COMPANY, draft.organization.trim())
          .withValue(ContactsContract.CommonDataKinds.Organization.TITLE, draft.jobTitle.trim())
          .build()
    }

    if (draft.address.isNotBlank()) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
          )
          .withValue(
            ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS,
            draft.address.trim(),
          )
          .build()
    }

    val results = context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
    val rawUri = results.firstOrNull()?.uri ?: return 0L
    val rawId = ContentUris.parseId(rawUri)
    var contactId = 0L
    context.contentResolver
      .query(
        ContactsContract.RawContacts.CONTENT_URI,
        arrayOf(ContactsContract.RawContacts.CONTACT_ID),
        "${ContactsContract.RawContacts._ID} = ?",
        arrayOf(rawId.toString()),
        null,
      )
      ?.use { c -> if (c.moveToFirst()) contactId = c.getLong(0) }
    return contactId
  }

  private fun updateExistingContact(contactId: Long, draft: ContactDraft) {
    val rawIds = mutableListOf<Long>()
    context.contentResolver
      .query(
        ContactsContract.RawContacts.CONTENT_URI,
        arrayOf(ContactsContract.RawContacts._ID),
        "${ContactsContract.RawContacts.CONTACT_ID} = ? AND ${ContactsContract.RawContacts.DELETED} = 0",
        arrayOf(contactId.toString()),
        null,
      )
      ?.use { c -> while (c.moveToNext()) rawIds += c.getLong(0) }

    val primaryRawId = rawIds.firstOrNull() ?: return
    val ops = ArrayList<ContentProviderOperation>()

    val mimeTypesToReplace =
      listOf(
        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
        ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
      )

    for (mime in mimeTypesToReplace) {
      ops +=
        ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
          .withSelection(
            "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
            arrayOf(primaryRawId.toString(), mime),
          )
          .build()
    }

    val fullName =
      listOf(draft.firstName.trim(), draft.lastName.trim())
        .filter { it.isNotBlank() }
        .joinToString(" ")
    if (fullName.isNotBlank()) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValue(ContactsContract.Data.RAW_CONTACT_ID, primaryRawId)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
          )
          .withValue(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, draft.firstName.trim())
          .withValue(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, draft.lastName.trim())
          .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, fullName)
          .build()
    }

    for (phone in draft.phones.filter { it.number.isNotBlank() }) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValue(ContactsContract.Data.RAW_CONTACT_ID, primaryRawId)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
          )
          .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, phone.number.trim())
          .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, phone.typeCode)
          .withValue(ContactsContract.Data.IS_SUPER_PRIMARY, if (phone.isPrimary) 1 else 0)
          .build()
    }

    for (email in draft.emails.filter { it.isNotBlank() }) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValue(ContactsContract.Data.RAW_CONTACT_ID, primaryRawId)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
          )
          .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, email.trim())
          .build()
    }

    if (draft.organization.isNotBlank() || draft.jobTitle.isNotBlank()) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValue(ContactsContract.Data.RAW_CONTACT_ID, primaryRawId)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
          )
          .withValue(ContactsContract.CommonDataKinds.Organization.COMPANY, draft.organization.trim())
          .withValue(ContactsContract.CommonDataKinds.Organization.TITLE, draft.jobTitle.trim())
          .build()
    }

    if (draft.address.isNotBlank()) {
      ops +=
        ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
          .withValue(ContactsContract.Data.RAW_CONTACT_ID, primaryRawId)
          .withValue(
            ContactsContract.Data.MIMETYPE,
            ContactsContract.CommonDataKinds.StructuredPostal.CONTENT_ITEM_TYPE,
          )
          .withValue(
            ContactsContract.CommonDataKinds.StructuredPostal.FORMATTED_ADDRESS,
            draft.address.trim(),
          )
          .build()
    }

    context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
  }

  suspend fun addPhoneToContact(contactId: Long, number: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      if (!hasWritePermission()) {
        return@withContext Result.failure(SecurityException("Permission WRITE_CONTACTS requise"))
      }
      runCatching {
        val detail = loadContactDetail(contactId) ?: error("Contact introuvable")
        val updatedPhones =
          detail.phones +
            ContactPhone(
              number = number.trim(),
              normalizedNumber = PhoneFormatter.normalizeNumber(number),
              typeLabel = "Mobile",
              isPrimary = detail.phones.isEmpty(),
            )
        updateExistingContact(
          contactId,
          ContactDraft(
            contactId = contactId,
            firstName = detail.firstName,
            lastName = detail.lastName,
            phones = updatedPhones,
            emails = detail.emails,
            organization = detail.organization,
            jobTitle = detail.jobTitle,
            address = detail.address,
          ),
        )
      }
    }

  suspend fun deleteContact(contactId: Long): Boolean =
    withContext(Dispatchers.IO) {
      if (!hasWritePermission()) return@withContext false
      context.contentResolver.delete(
        ContactsContract.RawContacts.CONTENT_URI,
        "${ContactsContract.RawContacts.CONTACT_ID} = ?",
        arrayOf(contactId.toString()),
      ) > 0
    }

  suspend fun mergeContacts(
    primaryContactId: Long,
    secondaryContactIds: List<Long>,
    selection: MergeSelection,
  ): Result<Long> =
    withContext(Dispatchers.IO) {
      if (!hasWritePermission()) {
        return@withContext Result.failure(SecurityException("Permission WRITE_CONTACTS requise"))
      }
      runCatching {
        updateExistingContact(
          primaryContactId,
          ContactDraft(
            contactId = primaryContactId,
            firstName = selection.firstName,
            lastName = selection.lastName,
            phones = selection.phones,
            emails = selection.emails,
            organization = selection.organization,
            jobTitle = selection.jobTitle,
            address = selection.address,
          ),
        )
        setStarred(primaryContactId, selection.keepStarred)
        for (secId in secondaryContactIds) {
          if (secId != primaryContactId) deleteContact(secId)
        }
        primaryContactId
      }
    }
}
