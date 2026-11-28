package com.example.data.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import com.example.data.model.CallDirection
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactCallStats
import com.example.data.model.GroupedCallItem
import com.example.domain.PhoneFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CallLogRepository(private val context: Context) {

  fun hasReadPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) ==
      PackageManager.PERMISSION_GRANTED

  fun hasWritePermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_CALL_LOG) ==
      PackageManager.PERMISSION_GRANTED

  suspend fun loadCallLogs(limit: Int = 400): List<CallLogEntry> =
    withContext(Dispatchers.IO) {
      if (!hasReadPermission()) return@withContext emptyList()

      val simLabels = resolveSimLabels()
      val entries = mutableListOf<CallLogEntry>()
      val projection =
        arrayOf(
          CallLog.Calls._ID,
          CallLog.Calls.NUMBER,
          CallLog.Calls.CACHED_NAME,
          CallLog.Calls.CACHED_PHOTO_URI,
          CallLog.Calls.TYPE,
          CallLog.Calls.DATE,
          CallLog.Calls.DURATION,
          CallLog.Calls.PHONE_ACCOUNT_ID,
        )

      context.contentResolver
        .query(
          CallLog.Calls.CONTENT_URI,
          projection,
          null,
          null,
          "${CallLog.Calls.DATE} DESC",
        )
        ?.use { cursor ->
          val idCol = cursor.getColumnIndexOrThrow(CallLog.Calls._ID)
          val numCol = cursor.getColumnIndexOrThrow(CallLog.Calls.NUMBER)
          val nameCol = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_NAME)
          val photoCol = cursor.getColumnIndexOrThrow(CallLog.Calls.CACHED_PHOTO_URI)
          val typeCol = cursor.getColumnIndexOrThrow(CallLog.Calls.TYPE)
          val dateCol = cursor.getColumnIndexOrThrow(CallLog.Calls.DATE)
          val durCol = cursor.getColumnIndexOrThrow(CallLog.Calls.DURATION)
          val accCol = cursor.getColumnIndexOrThrow(CallLog.Calls.PHONE_ACCOUNT_ID)

          var count = 0
          while (cursor.moveToNext() && count < limit) {
            count++
            val number = cursor.getString(numCol).orEmpty()
            val accountId = cursor.getString(accCol)
            val direction =
              when (cursor.getInt(typeCol)) {
                CallLog.Calls.INCOMING_TYPE -> CallDirection.INCOMING
                CallLog.Calls.OUTGOING_TYPE -> CallDirection.OUTGOING
                CallLog.Calls.MISSED_TYPE -> CallDirection.MISSED
                CallLog.Calls.REJECTED_TYPE -> CallDirection.REJECTED
                CallLog.Calls.BLOCKED_TYPE -> CallDirection.BLOCKED
                else -> CallDirection.INCOMING
              }
            entries +=
              CallLogEntry(
                id = cursor.getLong(idCol),
                number = number,
                normalizedNumber = PhoneFormatter.normalizeNumber(number),
                contactName = cursor.getString(nameCol)?.takeIf { it.isNotBlank() },
                photoUri = cursor.getString(photoCol)?.takeIf { it.isNotBlank() },
                direction = direction,
                timestampMillis = cursor.getLong(dateCol),
                durationSeconds = cursor.getLong(durCol),
                simLabel = accountId?.let { simLabels[it] },
                phoneAccountId = accountId,
              )
          }
        }
      entries
    }

  fun groupConsecutiveCalls(entries: List<CallLogEntry>): List<GroupedCallItem> {
    if (entries.isEmpty()) return emptyList()
    val grouped = mutableListOf<GroupedCallItem>()
    val currentBatch = mutableListOf<CallLogEntry>()

    for (entry in entries) {
      val prev = currentBatch.lastOrNull()
      val sameCaller =
        prev != null &&
          ((prev.normalizedNumber.isNotEmpty() &&
            PhoneFormatter.numbersMatch(prev.normalizedNumber, entry.normalizedNumber)) ||
            (prev.number.isBlank() && entry.number.isBlank()))
      if (prev == null || sameCaller) {
        currentBatch += entry
      } else {
        grouped +=
          GroupedCallItem(
            groupKey = "${currentBatch.first().id}_${currentBatch.size}",
            primaryEntry = currentBatch.first(),
            entries = currentBatch.toList(),
          )
        currentBatch.clear()
        currentBatch += entry
      }
    }
    if (currentBatch.isNotEmpty()) {
      grouped +=
        GroupedCallItem(
          groupKey = "${currentBatch.first().id}_${currentBatch.size}",
          primaryEntry = currentBatch.first(),
          entries = currentBatch.toList(),
        )
    }
    return grouped
  }

  fun computeStatsForNumber(entries: List<CallLogEntry>, number: String): ContactCallStats {
    val matching = entries.filter { PhoneFormatter.numbersMatch(it.number, number) }
    return ContactCallStats(
      totalCalls = matching.size,
      totalDurationSeconds = matching.sumOf { it.durationSeconds },
      missedToReturn = matching.count { it.direction == CallDirection.MISSED },
    )
  }

  suspend fun deleteCallLogEntries(ids: List<Long>): Boolean =
    withContext(Dispatchers.IO) {
      if (!hasWritePermission() || ids.isEmpty()) return@withContext false
      val placeholders = ids.joinToString(",") { "?" }
      val args = ids.map { it.toString() }.toTypedArray()
      context.contentResolver.delete(
        CallLog.Calls.CONTENT_URI,
        "${CallLog.Calls._ID} IN ($placeholders)",
        args,
      ) > 0
    }

  private fun resolveSimLabels(): Map<String, String> {
    if (
      ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) !=
      PackageManager.PERMISSION_GRANTED
    ) {
      return emptyMap()
    }
    val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager ?: return emptyMap()
    return runCatching {
      telecom.callCapablePhoneAccounts.mapIndexedNotNull { idx, handle ->
        val account = telecom.getPhoneAccount(handle)
        val label = account?.label?.toString()?.takeIf { it.isNotBlank() } ?: "SIM ${idx + 1}"
        handle.id to label
      }.toMap()
    }.getOrDefault(emptyMap())
  }
}
