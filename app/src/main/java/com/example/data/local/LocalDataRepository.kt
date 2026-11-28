package com.example.data.local

import com.example.domain.PhoneFormatter
import kotlinx.coroutines.flow.Flow

class LocalDataRepository(private val db: ObsidianDatabase) {
  private val noteDao = db.contactNoteDao()
  private val reminderDao = db.callReminderDao()
  private val favoriteOrderDao = db.favoriteOrderDao()
  private val spamDao = db.localSpamDao()

  val notes: Flow<List<ContactNoteEntity>> = noteDao.observeAll()
  val reminders: Flow<List<CallReminderEntity>> = reminderDao.observeAll()
  val favoriteOrders: Flow<List<FavoriteOrderEntity>> = favoriteOrderDao.observeAll()
  val spamEntries: Flow<List<LocalSpamEntity>> = spamDao.observeAll()

  fun observeNote(contactKey: String): Flow<ContactNoteEntity?> = noteDao.observeByKey(contactKey)

  suspend fun saveNote(contactKey: String, text: String) {
    if (text.isBlank()) {
      noteDao.deleteByKey(contactKey)
    } else {
      noteDao.upsert(ContactNoteEntity(contactKey = contactKey, noteText = text.trim()))
    }
  }

  suspend fun createReminder(
    contactName: String,
    phoneNumber: String,
    contactLookupKey: String,
    note: String,
    dueAtMillis: Long,
  ): Long =
    reminderDao.insert(
      CallReminderEntity(
        contactName = contactName,
        phoneNumber = phoneNumber,
        contactLookupKey = contactLookupKey,
        note = note.trim(),
        dueAtMillis = dueAtMillis,
      ),
    )

  suspend fun setReminderCompleted(id: Long, completed: Boolean) =
    reminderDao.setCompleted(id, completed)

  suspend fun rescheduleReminder(id: Long, newDueAt: Long) =
    reminderDao.reschedule(id, newDueAt)

  suspend fun deleteReminder(id: Long) = reminderDao.deleteById(id)

  suspend fun getReminderById(id: Long): CallReminderEntity? = reminderDao.getById(id)

  suspend fun saveFavoriteOrder(orderedContactIds: List<Long>) {
    favoriteOrderDao.clearAll()
    favoriteOrderDao.upsertAll(
      orderedContactIds.mapIndexed { index, id -> FavoriteOrderEntity(contactId = id, sortOrder = index) },
    )
  }

  suspend fun addSpamEntry(rawNumber: String, label: String = "Indésirable") {
    val norm = PhoneFormatter.normalizeNumber(rawNumber).ifBlank { rawNumber.trim() }
    if (norm.isNotBlank()) {
      spamDao.upsert(LocalSpamEntity(normalizedNumber = norm, rawNumber = rawNumber.trim(), label = label))
    }
  }

  suspend fun removeSpamEntry(rawOrNormalized: String) {
    val norm = PhoneFormatter.normalizeNumber(rawOrNormalized).ifBlank { rawOrNormalized.trim() }
    spamDao.delete(norm)
    spamDao.delete(rawOrNormalized.trim())
  }

  suspend fun exportSnapshot(): LocalSnapshot =
    LocalSnapshot(
      notes = noteDao.getAllOnce(),
      reminders = reminderDao.getAllOnce(),
      favoriteOrders = favoriteOrderDao.getAllOnce(),
      spamEntries = spamDao.getAllOnce(),
    )

  suspend fun restoreSnapshot(snapshot: LocalSnapshot) {
    snapshot.notes.forEach { noteDao.upsert(it) }
    snapshot.reminders.forEach { reminderDao.insert(it.copy(id = 0L)) }
    if (snapshot.favoriteOrders.isNotEmpty()) {
      favoriteOrderDao.clearAll()
      favoriteOrderDao.upsertAll(snapshot.favoriteOrders)
    }
    if (snapshot.spamEntries.isNotEmpty()) {
      spamDao.upsertAll(snapshot.spamEntries)
    }
  }
}

data class LocalSnapshot(
  val notes: List<ContactNoteEntity>,
  val reminders: List<CallReminderEntity>,
  val favoriteOrders: List<FavoriteOrderEntity>,
  val spamEntries: List<LocalSpamEntity>,
)
