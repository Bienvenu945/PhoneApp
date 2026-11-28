package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ObsidianAppContainer
import com.example.data.local.CallReminderEntity
import com.example.data.local.LocalSpamEntity
import com.example.data.model.CallFilter
import com.example.data.model.CallLogEntry
import com.example.data.model.ContactCallStats
import com.example.data.model.ContactDetail
import com.example.data.model.ContactDraft
import com.example.data.model.ContactSummary
import com.example.data.model.DateRangeFilter
import com.example.data.model.GroupedCallItem
import com.example.data.model.PermissionStatusItem
import com.example.data.model.SimAccount
import com.example.domain.PhoneFormatter
import com.example.domain.T9Matcher
import com.example.domain.T9SearchMatch
import com.example.reminders.ReminderScheduler
import com.example.telecom.CallController
import com.example.ui.theme.ObsidianSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
  private val container = ObsidianAppContainer.get(application)
  private val contactsRepo = container.contactsRepository
  private val callLogRepo = container.callLogRepository
  private val localRepo = container.localRepository
  private val settingsRepo = container.settingsRepository
  private val telecomGateway = container.telecomGateway

  val settings: StateFlow<ObsidianSettings> =
    settingsRepo.settingsFlow.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5_000),
      ObsidianSettings(),
    )

  val postCallSummary = CallController.postCallSummary

  val reminders: StateFlow<List<CallReminderEntity>> =
    localRepo.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val spamEntries: StateFlow<List<LocalSpamEntity>> =
    localRepo.spamEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val favoriteOrders =
    localRepo.favoriteOrders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  private val _dialNumber = MutableStateFlow("")
  val dialNumber: StateFlow<String> = _dialNumber

  private val _selectedSimIndex = MutableStateFlow(0)
  val selectedSimIndex: StateFlow<Int> = _selectedSimIndex

  private val _simAccounts = MutableStateFlow<List<SimAccount>>(emptyList())
  val simAccounts: StateFlow<List<SimAccount>> = _simAccounts

  private val _contacts = MutableStateFlow<List<ContactSummary>>(emptyList())
  val contacts: StateFlow<List<ContactSummary>> = _contacts

  private val _contactsLoading = MutableStateFlow(false)
  val contactsLoading: StateFlow<Boolean> = _contactsLoading

  private val _hasContactsPermission = MutableStateFlow(contactsRepo.hasReadPermission())
  val hasContactsPermission: StateFlow<Boolean> = _hasContactsPermission

  private val _hasWriteContactsPermission = MutableStateFlow(contactsRepo.hasWritePermission())
  val hasWriteContactsPermission: StateFlow<Boolean> = _hasWriteContactsPermission

  private val _callLogs = MutableStateFlow<List<CallLogEntry>>(emptyList())
  val callLogs: StateFlow<List<CallLogEntry>> = _callLogs

  private val _callLogsLoading = MutableStateFlow(false)
  val callLogsLoading: StateFlow<Boolean> = _callLogsLoading

  private val _hasCallLogPermission = MutableStateFlow(callLogRepo.hasReadPermission())
  val hasCallLogPermission: StateFlow<Boolean> = _hasCallLogPermission

  private val _isDefaultDialer = MutableStateFlow(telecomGateway.isDefaultDialer())
  val isDefaultDialer: StateFlow<Boolean> = _isDefaultDialer

  private val _systemBlockedNumbers = MutableStateFlow<List<String>>(emptyList())
  val systemBlockedNumbers: StateFlow<List<String>> = _systemBlockedNumbers

  private val _permissionsAudit = MutableStateFlow<List<PermissionStatusItem>>(emptyList())
  val permissionsAudit: StateFlow<List<PermissionStatusItem>> = _permissionsAudit

  private val _contactSearchQuery = MutableStateFlow("")
  val contactSearchQuery: StateFlow<String> = _contactSearchQuery

  private val _recentsFilter = MutableStateFlow(CallFilter.ALL)
  val recentsFilter: StateFlow<CallFilter> = _recentsFilter

  private val _recentsDateFilter = MutableStateFlow(DateRangeFilter.ALL)
  val recentsDateFilter: StateFlow<DateRangeFilter> = _recentsDateFilter

  private val _customDateRangeMillis = MutableStateFlow<Pair<Long?, Long?>>(null to null)
  val customDateRangeMillis: StateFlow<Pair<Long?, Long?>> = _customDateRangeMillis

  private val _recentsSearchQuery = MutableStateFlow("")
  val recentsSearchQuery: StateFlow<String> = _recentsSearchQuery

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage

  val t9Matches: StateFlow<List<T9SearchMatch>> =
    combine(_dialNumber, _contacts, settings) { query, contactList, prefs ->
      T9Matcher.search(query, contactList, prefs.t9Enabled)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val orderedFavorites: StateFlow<List<ContactSummary>> =
    combine(_contacts, favoriteOrders) { contactList, orders ->
      val orderMap = orders.associate { it.contactId to it.sortOrder }
      contactList
        .filter { it.isStarred }
        .sortedWith(
          compareBy<ContactSummary> { orderMap[it.id] ?: Int.MAX_VALUE }
            .thenBy { it.displayName.lowercase() },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val frequentContacts: StateFlow<List<ContactSummary>> =
    combine(_contacts, settings) { contactList, prefs ->
      if (!prefs.frequentContactsEnabled) {
        emptyList()
      } else {
        contactList
          .filter { it.timesContacted > 0 || it.lastTimeContacted > 0L }
          .sortedWith(
            compareByDescending<ContactSummary> { it.timesContacted }
              .thenByDescending { it.lastTimeContacted },
          )
          .take(10)
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val filteredContacts: StateFlow<List<ContactSummary>> =
    combine(_contacts, _contactSearchQuery) { list, query ->
      val q = query.trim()
      if (q.isEmpty()) {
        list
      } else {
        val normQuery = PhoneFormatter.stripAccents(q).lowercase()
        val digitQuery = q.filter { it.isDigit() }
        list.filter { c ->
          PhoneFormatter.stripAccents(c.displayName).lowercase().contains(normQuery) ||
            c.phones.any { p ->
              p.number.contains(q) || (digitQuery.isNotEmpty() && p.normalizedNumber.contains(digitQuery))
            }
        }
      }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  val groupedRecents: StateFlow<List<GroupedCallItem>> =
    combine(
      _callLogs,
      _recentsFilter,
      _recentsDateFilter,
      _customDateRangeMillis,
      _recentsSearchQuery,
    ) { logs, filter, dateFilter, customRange, query ->
      val now = System.currentTimeMillis()
      val dayStart = now - (now % 86_400_000L)
      val filtered =
        logs.filter { entry ->
          val typeOk =
            when (filter) {
              CallFilter.ALL -> true
              CallFilter.MISSED -> entry.direction == com.example.data.model.CallDirection.MISSED
              CallFilter.INCOMING -> entry.direction == com.example.data.model.CallDirection.INCOMING
              CallFilter.OUTGOING -> entry.direction == com.example.data.model.CallDirection.OUTGOING
            }
          val dateOk =
            when (dateFilter) {
              DateRangeFilter.ALL -> true
              DateRangeFilter.TODAY -> entry.timestampMillis >= dayStart
              DateRangeFilter.LAST_7_DAYS -> entry.timestampMillis >= now - 7L * 86_400_000L
              DateRangeFilter.LAST_30_DAYS -> entry.timestampMillis >= now - 30L * 86_400_000L
              DateRangeFilter.CUSTOM -> {
                val start = customRange.first ?: Long.MIN_VALUE
                val end = customRange.second ?: Long.MAX_VALUE
                entry.timestampMillis in start..end
              }
            }
          val q = query.trim()
          val queryOk =
            if (q.isEmpty()) true
            else {
              val normQ = PhoneFormatter.stripAccents(q).lowercase()
              (entry.contactName?.let { PhoneFormatter.stripAccents(it).lowercase().contains(normQ) } ==
                true) || entry.number.contains(q)
            }
          typeOk && dateOk && queryOk
        }
      callLogRepo.groupConsecutiveCalls(filtered)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

  init {
    refreshAll()
  }

  fun refreshAll() {
    _hasContactsPermission.value = contactsRepo.hasReadPermission()
    _hasWriteContactsPermission.value = contactsRepo.hasWritePermission()
    _hasCallLogPermission.value = callLogRepo.hasReadPermission()
    _isDefaultDialer.value = telecomGateway.isDefaultDialer()
    _simAccounts.value = telecomGateway.getSimAccounts()
    _permissionsAudit.value = telecomGateway.auditPermissions()

    viewModelScope.launch {
      if (_hasContactsPermission.value) {
        _contactsLoading.value = true
        _contacts.value = contactsRepo.loadAllContacts()
        _contactsLoading.value = false
      }
      if (_hasCallLogPermission.value) {
        _callLogsLoading.value = true
        _callLogs.value = callLogRepo.loadCallLogs()
        _callLogsLoading.value = false
      }
      _systemBlockedNumbers.value = telecomGateway.loadSystemBlockedNumbers()
    }
  }

  fun appendDigit(digit: String) {
    _dialNumber.value += digit
  }

  fun setDialNumber(number: String) {
    _dialNumber.value = number
  }

  fun backspaceDigit() {
    if (_dialNumber.value.isNotEmpty()) {
      _dialNumber.value = _dialNumber.value.dropLast(1)
    }
  }

  fun clearDialNumber() {
    _dialNumber.value = ""
  }

  fun cycleSimAccount() {
    val sims = _simAccounts.value
    if (sims.size >= 2) {
      _selectedSimIndex.value = (_selectedSimIndex.value + 1) % sims.size
    }
  }

  fun selectSimIndex(idx: Int) {
    _selectedSimIndex.value = idx
  }

  fun placeCall(number: String) {
    val sim = _simAccounts.value.getOrNull(_selectedSimIndex.value)?.handle
    telecomGateway.placeCall(number, sim)
  }

  fun openSystemSms(number: String) = telecomGateway.openSystemSms(number)

  fun openAppSettings() = telecomGateway.openAppSettings()

  fun createDefaultDialerIntent() = telecomGateway.createDefaultDialerIntent()

  fun setContactSearchQuery(query: String) {
    _contactSearchQuery.value = query
  }

  fun setRecentsFilter(filter: CallFilter) {
    _recentsFilter.value = filter
  }

  fun setRecentsDateFilter(filter: DateRangeFilter) {
    _recentsDateFilter.value = filter
  }

  fun setCustomDateRange(startMillis: Long?, endMillis: Long?) {
    _customDateRangeMillis.value = startMillis to endMillis
    _recentsDateFilter.value = DateRangeFilter.CUSTOM
  }

  fun setRecentsSearchQuery(query: String) {
    _recentsSearchQuery.value = query
  }

  fun moveFavorite(contactId: Long, delta: Int) {
    viewModelScope.launch {
      val currentIds = orderedFavorites.value.map { it.id }.toMutableList()
      val idx = currentIds.indexOf(contactId)
      if (idx == -1) return@launch
      val target = (idx + delta).coerceIn(0, currentIds.lastIndex)
      if (target != idx) {
        val item = currentIds.removeAt(idx)
        currentIds.add(target, item)
        localRepo.saveFavoriteOrder(currentIds)
      }
    }
  }

  suspend fun loadContactDetail(contactId: Long): ContactDetail? =
    contactsRepo.loadContactDetail(contactId)

  fun observePrivateNote(contactKey: String) = localRepo.observeNote(contactKey)

  fun savePrivateNote(contactKey: String, text: String) {
    viewModelScope.launch { localRepo.saveNote(contactKey, text) }
  }

  fun toggleFavorite(contactId: Long, starred: Boolean) {
    viewModelScope.launch {
      contactsRepo.setStarred(contactId, starred)
      refreshAll()
    }
  }

  fun setPreferredPhone(dataId: Long, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      contactsRepo.setPreferredPhone(dataId)
      refreshAll()
      onDone()
    }
  }

  fun saveContact(draft: ContactDraft, onSaved: (Long) -> Unit = {}) {
    viewModelScope.launch {
      contactsRepo
        .saveContact(draft)
        .onSuccess { id ->
          refreshAll()
          onSaved(id)
        }
        .onFailure { err -> showMessage(err.localizedMessage ?: "Impossible d’enregistrer le contact") }
    }
  }

  fun addPhoneToExistingContact(contactId: Long, number: String, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      contactsRepo
        .addPhoneToContact(contactId, number)
        .onSuccess {
          refreshAll()
          onDone()
        }
        .onFailure { err -> showMessage(err.localizedMessage ?: "Erreur lors de l’ajout") }
    }
  }

  fun deleteContact(contactId: Long, onDeleted: () -> Unit = {}) {
    viewModelScope.launch {
      if (contactsRepo.deleteContact(contactId)) {
        refreshAll()
        onDeleted()
      } else {
        showMessage("Impossible de supprimer ce contact")
      }
    }
  }

  fun deleteCallLogEntries(ids: List<Long>) {
    viewModelScope.launch {
      if (callLogRepo.deleteCallLogEntries(ids)) {
        refreshAll()
      } else {
        showMessage("Permission WRITE_CALL_LOG requise pour supprimer")
      }
    }
  }

  fun getStatsForNumber(number: String): ContactCallStats =
    callLogRepo.computeStatsForNumber(_callLogs.value, number)

  fun getHistoryForContact(phones: List<String>): List<CallLogEntry> =
    _callLogs.value.filter { entry -> phones.any { PhoneFormatter.numbersMatch(entry.number, it) } }

  fun isNumberBlockedOrSpam(number: String): Boolean {
    val inSystem = _systemBlockedNumbers.value.any { PhoneFormatter.numbersMatch(it, number) }
    val inLocal = spamEntries.value.any { PhoneFormatter.numbersMatch(it.rawNumber, number) }
    return inSystem || inLocal
  }

  fun blockOrMarkSpam(number: String, label: String = "Indésirable") {
    viewModelScope.launch {
      val systemBlocked = telecomGateway.blockNumberSystem(number)
      localRepo.addSpamEntry(number, label)
      _systemBlockedNumbers.value = telecomGateway.loadSystemBlockedNumbers()
      showMessage(
        if (systemBlocked) "Numéro bloqué par le système Android"
        else "Numéro ajouté à votre liste locale d’indésirables",
      )
    }
  }

  fun unblockNumber(number: String) {
    viewModelScope.launch {
      telecomGateway.unblockNumberSystem(number)
      localRepo.removeSpamEntry(number)
      _systemBlockedNumbers.value = telecomGateway.loadSystemBlockedNumbers()
    }
  }

  fun createReminder(
    contactName: String,
    phoneNumber: String,
    lookupKey: String,
    note: String,
    dueAtMillis: Long,
  ) {
    viewModelScope.launch {
      val id = localRepo.createReminder(contactName, phoneNumber, lookupKey, note, dueAtMillis)
      ReminderScheduler.schedule(getApplication(), id, contactName, phoneNumber, note, dueAtMillis)
      showMessage("Rappel planifié")
    }
  }

  fun completeReminder(id: Long, completed: Boolean) {
    viewModelScope.launch {
      localRepo.setReminderCompleted(id, completed)
      if (completed) ReminderScheduler.cancel(getApplication(), id)
    }
  }

  fun snoozeReminder(reminder: CallReminderEntity, addMillis: Long) {
    viewModelScope.launch {
      val newDue = maxOf(System.currentTimeMillis(), reminder.dueAtMillis) + addMillis
      localRepo.rescheduleReminder(reminder.id, newDue)
      ReminderScheduler.schedule(
        getApplication(),
        reminder.id,
        reminder.contactName,
        reminder.phoneNumber,
        reminder.note,
        newDue,
      )
    }
  }

  fun deleteReminder(id: Long) {
    viewModelScope.launch {
      ReminderScheduler.cancel(getApplication(), id)
      localRepo.deleteReminder(id)
    }
  }

  fun updateSettings(transform: (ObsidianSettings) -> ObsidianSettings) {
    viewModelScope.launch { settingsRepo.update(transform) }
  }

  fun dismissPostCallSummary() = CallController.dismissPostCallSummary()

  fun showMessage(msg: String) {
    _snackbarMessage.value = msg
  }

  fun clearMessage() {
    _snackbarMessage.value = null
  }
}
