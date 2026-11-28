package com.example.domain

import com.example.data.local.CallReminderEntity
import com.example.data.local.ContactNoteEntity
import com.example.data.local.FavoriteOrderEntity
import com.example.data.local.LocalSpamEntity
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AvatarStyle
import com.example.ui.theme.DigitScale
import com.example.ui.theme.GlassIntensity
import com.example.ui.theme.ObsidianSettings
import com.example.ui.theme.StartTab
import com.example.ui.theme.SurfaceMode
import org.json.JSONArray
import org.json.JSONObject

data class ObsidianBackupBundle(
  val schemaVersion: Int,
  val exportedAtMillis: Long,
  val notes: List<ContactNoteEntity>,
  val reminders: List<CallReminderEntity>,
  val favoriteOrders: List<FavoriteOrderEntity>,
  val spamEntries: List<LocalSpamEntity>,
  val settings: ObsidianSettings,
)

object BackupCodec {
  const val CURRENT_VERSION = 1

  fun encode(bundle: ObsidianBackupBundle): String {
    val root = JSONObject()
    root.put("app", "OBSIDIAN_PHONE")
    root.put("schemaVersion", bundle.schemaVersion)
    root.put("exportedAtMillis", bundle.exportedAtMillis)

    val notesArray = JSONArray()
    bundle.notes.forEach { n ->
      notesArray.put(
        JSONObject().apply {
          put("contactKey", n.contactKey)
          put("noteText", n.noteText)
          put("updatedAt", n.updatedAt)
        },
      )
    }
    root.put("notes", notesArray)

    val remindersArray = JSONArray()
    bundle.reminders.forEach { r ->
      remindersArray.put(
        JSONObject().apply {
          put("contactName", r.contactName)
          put("phoneNumber", r.phoneNumber)
          put("contactLookupKey", r.contactLookupKey)
          put("note", r.note)
          put("dueAtMillis", r.dueAtMillis)
          put("completed", r.completed)
          put("createdAt", r.createdAt)
        },
      )
    }
    root.put("reminders", remindersArray)

    val favArray = JSONArray()
    bundle.favoriteOrders.forEach { f ->
      favArray.put(
        JSONObject().apply {
          put("contactId", f.contactId)
          put("sortOrder", f.sortOrder)
        },
      )
    }
    root.put("favoriteOrders", favArray)

    val spamArray = JSONArray()
    bundle.spamEntries.forEach { s ->
      spamArray.put(
        JSONObject().apply {
          put("normalizedNumber", s.normalizedNumber)
          put("rawNumber", s.rawNumber)
          put("label", s.label)
          put("createdAt", s.createdAt)
        },
      )
    }
    root.put("spamEntries", spamArray)

    val settingsObj =
      JSONObject().apply {
        put("surfaceMode", bundle.settings.surfaceMode.name)
        put("glassIntensity", bundle.settings.glassIntensity.name)
        put("accentPalette", bundle.settings.accentPalette.name)
        put("digitScale", bundle.settings.digitScale.name)
        put("avatarStyle", bundle.settings.avatarStyle.name)
        put("reducedTransparency", bundle.settings.reducedTransparency)
        put("reducedMotion", bundle.settings.reducedMotion)
        put("startTab", bundle.settings.startTab.name)
        put("hapticsEnabled", bundle.settings.hapticsEnabled)
        put("confirmBeforeCall", bundle.settings.confirmBeforeCall)
        put("t9Enabled", bundle.settings.t9Enabled)
        put("frequentContactsEnabled", bundle.settings.frequentContactsEnabled)
        put("postCallSummaryEnabled", bundle.settings.postCallSummaryEnabled)
        put("remindersEnabled", bundle.settings.remindersEnabled)
      }
    root.put("settings", settingsObj)
    return root.toString(2)
  }

  fun decode(rawJson: String): Result<ObsidianBackupBundle> = runCatching {
    val root = JSONObject(rawJson)
    require(root.optString("app") == "OBSIDIAN_PHONE") { "Format de sauvegarde non reconnu" }
    val version = root.optInt("schemaVersion", -1)
    require(version in 1..CURRENT_VERSION) { "Version de sauvegarde non supportée ($version)" }

    val notes = mutableListOf<ContactNoteEntity>()
    val notesArr = root.optJSONArray("notes") ?: JSONArray()
    for (i in 0 until notesArr.length()) {
      val o = notesArr.getJSONObject(i)
      val key = o.optString("contactKey")
      if (key.isNotBlank()) {
        notes +=
          ContactNoteEntity(
            contactKey = key,
            noteText = o.optString("noteText"),
            updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
          )
      }
    }

    val reminders = mutableListOf<CallReminderEntity>()
    val remArr = root.optJSONArray("reminders") ?: JSONArray()
    for (i in 0 until remArr.length()) {
      val o = remArr.getJSONObject(i)
      val phone = o.optString("phoneNumber")
      if (phone.isNotBlank()) {
        reminders +=
          CallReminderEntity(
            contactName = o.optString("contactName"),
            phoneNumber = phone,
            contactLookupKey = o.optString("contactLookupKey"),
            note = o.optString("note"),
            dueAtMillis = o.optLong("dueAtMillis", System.currentTimeMillis()),
            completed = o.optBoolean("completed", false),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
          )
      }
    }

    val favs = mutableListOf<FavoriteOrderEntity>()
    val favArr = root.optJSONArray("favoriteOrders") ?: JSONArray()
    for (i in 0 until favArr.length()) {
      val o = favArr.getJSONObject(i)
      val cid = o.optLong("contactId", -1L)
      if (cid > 0L) {
        favs += FavoriteOrderEntity(contactId = cid, sortOrder = o.optInt("sortOrder", i))
      }
    }

    val spams = mutableListOf<LocalSpamEntity>()
    val spamArr = root.optJSONArray("spamEntries") ?: JSONArray()
    for (i in 0 until spamArr.length()) {
      val o = spamArr.getJSONObject(i)
      val norm = o.optString("normalizedNumber")
      if (norm.isNotBlank()) {
        spams +=
          LocalSpamEntity(
            normalizedNumber = norm,
            rawNumber = o.optString("rawNumber", norm),
            label = o.optString("label", "Indésirable"),
            createdAt = o.optLong("createdAt", System.currentTimeMillis()),
          )
      }
    }

    val sObj = root.optJSONObject("settings")
    val settings =
      if (sObj != null) {
        ObsidianSettings(
          surfaceMode = enumOrDefault(sObj.optString("surfaceMode"), SurfaceMode.AMOLED),
          glassIntensity = enumOrDefault(sObj.optString("glassIntensity"), GlassIntensity.SUBTLE),
          accentPalette = enumOrDefault(sObj.optString("accentPalette"), AccentPalette.ICE_BLUE),
          digitScale = enumOrDefault(sObj.optString("digitScale"), DigitScale.STANDARD),
          avatarStyle = enumOrDefault(sObj.optString("avatarStyle"), AvatarStyle.CIRCLE),
          reducedTransparency = sObj.optBoolean("reducedTransparency", false),
          reducedMotion = sObj.optBoolean("reducedMotion", false),
          startTab = enumOrDefault(sObj.optString("startTab"), StartTab.DIALER),
          hapticsEnabled = sObj.optBoolean("hapticsEnabled", true),
          confirmBeforeCall = sObj.optBoolean("confirmBeforeCall", false),
          t9Enabled = sObj.optBoolean("t9Enabled", true),
          frequentContactsEnabled = sObj.optBoolean("frequentContactsEnabled", true),
          postCallSummaryEnabled = sObj.optBoolean("postCallSummaryEnabled", true),
          remindersEnabled = sObj.optBoolean("remindersEnabled", true),
        )
      } else {
        ObsidianSettings()
      }

    ObsidianBackupBundle(
      schemaVersion = version,
      exportedAtMillis = root.optLong("exportedAtMillis", System.currentTimeMillis()),
      notes = notes,
      reminders = reminders,
      favoriteOrders = favs,
      spamEntries = spams,
      settings = settings,
    )
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(value: String, fallback: T): T =
    runCatching { enumValueOf<T>(value) }.getOrDefault(fallback)
}
