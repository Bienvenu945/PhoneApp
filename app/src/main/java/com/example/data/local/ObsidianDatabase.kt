package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "contact_notes")
data class ContactNoteEntity(
  @PrimaryKey val contactKey: String,
  val noteText: String,
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "call_reminders")
data class CallReminderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val contactName: String,
  val phoneNumber: String,
  val contactLookupKey: String = "",
  val note: String = "",
  val dueAtMillis: Long,
  val completed: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "favorite_orders")
data class FavoriteOrderEntity(
  @PrimaryKey val contactId: Long,
  val sortOrder: Int,
)

@Entity(tableName = "local_spam")
data class LocalSpamEntity(
  @PrimaryKey val normalizedNumber: String,
  val rawNumber: String,
  val label: String = "Indésirable",
  val createdAt: Long = System.currentTimeMillis(),
)

@Dao
interface ContactNoteDao {
  @Query("SELECT * FROM contact_notes ORDER BY updatedAt DESC")
  fun observeAll(): Flow<List<ContactNoteEntity>>

  @Query("SELECT * FROM contact_notes WHERE contactKey = :key LIMIT 1")
  fun observeByKey(key: String): Flow<ContactNoteEntity?>

  @Query("SELECT * FROM contact_notes")
  suspend fun getAllOnce(): List<ContactNoteEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(note: ContactNoteEntity)

  @Query("DELETE FROM contact_notes WHERE contactKey = :key")
  suspend fun deleteByKey(key: String)
}

@Dao
interface CallReminderDao {
  @Query("SELECT * FROM call_reminders ORDER BY completed ASC, dueAtMillis ASC")
  fun observeAll(): Flow<List<CallReminderEntity>>

  @Query("SELECT * FROM call_reminders")
  suspend fun getAllOnce(): List<CallReminderEntity>

  @Query("SELECT * FROM call_reminders WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): CallReminderEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(reminder: CallReminderEntity): Long

  @Query("UPDATE call_reminders SET completed = :completed WHERE id = :id")
  suspend fun setCompleted(id: Long, completed: Boolean)

  @Query("UPDATE call_reminders SET dueAtMillis = :newDueAt, completed = 0 WHERE id = :id")
  suspend fun reschedule(id: Long, newDueAt: Long)

  @Query("DELETE FROM call_reminders WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface FavoriteOrderDao {
  @Query("SELECT * FROM favorite_orders ORDER BY sortOrder ASC")
  fun observeAll(): Flow<List<FavoriteOrderEntity>>

  @Query("SELECT * FROM favorite_orders ORDER BY sortOrder ASC")
  suspend fun getAllOnce(): List<FavoriteOrderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(items: List<FavoriteOrderEntity>)

  @Query("DELETE FROM favorite_orders")
  suspend fun clearAll()
}

@Dao
interface LocalSpamDao {
  @Query("SELECT * FROM local_spam ORDER BY createdAt DESC")
  fun observeAll(): Flow<List<LocalSpamEntity>>

  @Query("SELECT * FROM local_spam ORDER BY createdAt DESC")
  suspend fun getAllOnce(): List<LocalSpamEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(entry: LocalSpamEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAll(entries: List<LocalSpamEntity>)

  @Query("DELETE FROM local_spam WHERE normalizedNumber = :normalized")
  suspend fun delete(normalized: String)
}

@Database(
  entities = [
    ContactNoteEntity::class,
    CallReminderEntity::class,
    FavoriteOrderEntity::class,
    LocalSpamEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class ObsidianDatabase : RoomDatabase() {
  abstract fun contactNoteDao(): ContactNoteDao
  abstract fun callReminderDao(): CallReminderDao
  abstract fun favoriteOrderDao(): FavoriteOrderDao
  abstract fun localSpamDao(): LocalSpamDao

  companion object {
    @Volatile private var instance: ObsidianDatabase? = null

    fun getInstance(context: Context): ObsidianDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                ObsidianDatabase::class.java,
                "obsidian_phone.db",
              )
              .build()
              .also { instance = it }
        }
  }
}
