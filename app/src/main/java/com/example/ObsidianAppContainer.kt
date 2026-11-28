package com.example

import android.content.Context
import com.example.data.local.LocalDataRepository
import com.example.data.local.ObsidianDatabase
import com.example.data.local.SettingsRepository
import com.example.data.system.CallLogRepository
import com.example.data.system.ContactsRepository
import com.example.data.system.TelecomGateway

class ObsidianAppContainer(context: Context) {
  private val appContext = context.applicationContext

  val database: ObsidianDatabase by lazy { ObsidianDatabase.getInstance(appContext) }
  val localRepository: LocalDataRepository by lazy { LocalDataRepository(database) }
  val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
  val contactsRepository: ContactsRepository by lazy { ContactsRepository(appContext) }
  val callLogRepository: CallLogRepository by lazy { CallLogRepository(appContext) }
  val telecomGateway: TelecomGateway by lazy { TelecomGateway(appContext) }

  companion object {
    @Volatile private var instance: ObsidianAppContainer? = null

    fun get(context: Context): ObsidianAppContainer =
      instance
        ?: synchronized(this) {
          instance ?: ObsidianAppContainer(context).also { instance = it }
        }
  }
}
