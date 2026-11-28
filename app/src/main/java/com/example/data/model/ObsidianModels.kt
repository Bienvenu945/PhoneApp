package com.example.data.model

import android.telecom.PhoneAccountHandle

data class ContactPhone(
  val dataId: Long = 0L,
  val number: String,
  val normalizedNumber: String,
  val typeLabel: String = "Mobile",
  val typeCode: Int = 2,
  val isPrimary: Boolean = false,
)

data class ContactSummary(
  val id: Long,
  val lookupKey: String,
  val displayName: String,
  val photoUri: String?,
  val phones: List<ContactPhone>,
  val isStarred: Boolean,
  val timesContacted: Int = 0,
  val lastTimeContacted: Long = 0L,
) {
  val primaryPhone: ContactPhone?
    get() = phones.firstOrNull { it.isPrimary } ?: phones.firstOrNull()
}

data class ContactDetail(
  val id: Long,
  val lookupKey: String,
  val firstName: String,
  val lastName: String,
  val displayName: String,
  val photoUri: String?,
  val phones: List<ContactPhone>,
  val emails: List<String>,
  val organization: String,
  val jobTitle: String,
  val address: String,
  val isStarred: Boolean,
)

data class ContactDraft(
  val contactId: Long? = null,
  val firstName: String = "",
  val lastName: String = "",
  val phones: List<ContactPhone> = listOf(ContactPhone(number = "", normalizedNumber = "")),
  val emails: List<String> = emptyList(),
  val organization: String = "",
  val jobTitle: String = "",
  val address: String = "",
)

enum class CallDirection {
  INCOMING,
  OUTGOING,
  MISSED,
  REJECTED,
  BLOCKED,
}

enum class CallFilter {
  ALL,
  MISSED,
  INCOMING,
  OUTGOING,
}

enum class DateRangeFilter {
  ALL,
  TODAY,
  LAST_7_DAYS,
  LAST_30_DAYS,
  CUSTOM,
}

data class CallLogEntry(
  val id: Long,
  val number: String,
  val normalizedNumber: String,
  val contactName: String?,
  val photoUri: String?,
  val direction: CallDirection,
  val timestampMillis: Long,
  val durationSeconds: Long,
  val simLabel: String?,
  val phoneAccountId: String?,
)

data class GroupedCallItem(
  val groupKey: String,
  val primaryEntry: CallLogEntry,
  val entries: List<CallLogEntry>,
) {
  val count: Int get() = entries.size
}

data class ContactCallStats(
  val totalCalls: Int,
  val totalDurationSeconds: Long,
  val missedToReturn: Int,
)

data class SimAccount(
  val id: String,
  val handle: PhoneAccountHandle,
  val label: String,
  val slotIndex: Int,
)

enum class DuplicateConfidence {
  EXACT_NUMBER,
  PROBABLE_NAME,
}

data class DuplicateCluster(
  val id: String,
  val confidence: DuplicateConfidence,
  val reason: String,
  val contacts: List<ContactDetail>,
)

data class MergeSelection(
  val firstName: String,
  val lastName: String,
  val phones: List<ContactPhone>,
  val emails: List<String>,
  val organization: String,
  val jobTitle: String,
  val address: String,
  val keepStarred: Boolean,
)

data class VCardContact(
  val fullName: String,
  val firstName: String,
  val lastName: String,
  val phones: List<ContactPhone>,
  val emails: List<String>,
  val organization: String,
  val jobTitle: String,
  val address: String,
)

data class PostCallSummary(
  val displayName: String?,
  val number: String,
  val timestampMillis: Long,
  val durationSeconds: Long,
  val simLabel: String?,
)

data class PermissionStatusItem(
  val key: String,
  val permission: String,
  val titleFr: String,
  val titleEn: String,
  val purposeFr: String,
  val purposeEn: String,
  val granted: Boolean,
)
