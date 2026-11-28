package com.example.data.system

import android.Manifest
import android.app.role.RoleManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.BlockedNumberContract
import android.provider.Settings
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import com.example.data.model.PermissionStatusItem
import com.example.data.model.SimAccount
import com.example.domain.PhoneFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class TelecomGateway(private val context: Context) {

  private val telecomManager: TelecomManager?
    get() = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager

  fun isDefaultDialer(): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      roleManager?.isRoleHeld(RoleManager.ROLE_DIALER) == true
    } else {
      telecomManager?.defaultDialerPackage == context.packageName
    }
  }

  fun createDefaultDialerIntent(): Intent? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_DIALER)) {
        roleManager.createRequestRoleIntent(RoleManager.ROLE_DIALER)
      } else {
        null
      }
    } else {
      Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER).apply {
        putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
      }
    }
  }

  fun getSimAccounts(): List<SimAccount> {
    if (
      ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) !=
      PackageManager.PERMISSION_GRANTED
    ) {
      return emptyList()
    }
    return runCatching {
      val tm = telecomManager ?: return emptyList()
      tm.callCapablePhoneAccounts.mapIndexed { idx, handle ->
        val acct = tm.getPhoneAccount(handle)
        val label = acct?.label?.toString()?.takeIf { it.isNotBlank() } ?: "SIM ${idx + 1}"
        SimAccount(id = handle.id, handle = handle, label = label, slotIndex = idx + 1)
      }
    }.getOrDefault(emptyList())
  }

  fun placeCall(number: String, simHandle: PhoneAccountHandle? = null): Boolean {
    val cleanNumber = number.trim()
    if (cleanNumber.isEmpty()) return false
    val uri = Uri.fromParts("tel", cleanNumber, null)

    // Emergency numbers when not default dialer must safely defer to ACTION_DIAL per Android guidelines
    if (PhoneFormatter.isEmergencyNumber(cleanNumber) && !isDefaultDialer()) {
      openSystemDialer(cleanNumber)
      return true
    }

    val hasCallPerm =
      ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) ==
        PackageManager.PERMISSION_GRANTED

    if (hasCallPerm) {
      val extras =
        Bundle().apply {
          if (simHandle != null) {
            putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, simHandle)
          }
        }
      return runCatching {
        telecomManager?.placeCall(uri, extras)
        true
      }.getOrElse {
        openSystemDialer(cleanNumber)
        false
      }
    }

    openSystemDialer(cleanNumber)
    return true
  }

  fun openSystemDialer(number: String) {
    val intent =
      Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number.trim(), null)).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    runCatching { context.startActivity(intent) }
  }

  fun openSystemSms(number: String) {
    val intent =
      Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(number.trim())}")).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    runCatching { context.startActivity(intent) }
  }

  fun openAppSettings() {
    val intent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    runCatching { context.startActivity(intent) }
  }

  fun canUseSystemBlocking(): Boolean =
    isDefaultDialer() && BlockedNumberContract.canCurrentUserBlockNumbers(context)

  suspend fun loadSystemBlockedNumbers(): List<String> =
    withContext(Dispatchers.IO) {
      if (!canUseSystemBlocking()) return@withContext emptyList()
      runCatching {
        val list = mutableListOf<String>()
        context.contentResolver
          .query(
            BlockedNumberContract.BlockedNumbers.CONTENT_URI,
            arrayOf(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER),
            null,
            null,
            null,
          )
          ?.use { c ->
            while (c.moveToNext()) {
              c.getString(0)?.takeIf { it.isNotBlank() }?.let { list += it }
            }
          }
        list
      }.getOrDefault(emptyList())
    }

  suspend fun blockNumberSystem(number: String): Boolean =
    withContext(Dispatchers.IO) {
      if (!canUseSystemBlocking()) return@withContext false
      runCatching {
        val values =
          ContentValues().apply {
            put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number.trim())
          }
        context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, values) != null
      }.getOrDefault(false)
    }

  suspend fun unblockNumberSystem(number: String): Boolean =
    withContext(Dispatchers.IO) {
      if (!canUseSystemBlocking()) return@withContext false
      runCatching {
        BlockedNumberContract.unblock(context, number.trim()) > 0
      }.getOrDefault(false)
    }

  fun auditPermissions(): List<PermissionStatusItem> {
    fun granted(perm: String): Boolean =
      ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

    val items =
      mutableListOf(
        PermissionStatusItem(
          key = "contacts_read",
          permission = Manifest.permission.READ_CONTACTS,
          titleFr = "Lecture des contacts",
          titleEn = "Read Contacts",
          purposeFr = "Afficher votre répertoire, les favoris et la recherche T9.",
          purposeEn = "Display your directory, favorites, and T9 search.",
          granted = granted(Manifest.permission.READ_CONTACTS),
        ),
        PermissionStatusItem(
          key = "contacts_write",
          permission = Manifest.permission.WRITE_CONTACTS,
          titleFr = "Modification des contacts",
          titleEn = "Write Contacts",
          purposeFr = "Créer, modifier, fusionner et importer des contacts.",
          purposeEn = "Create, edit, merge, and import contacts.",
          granted = granted(Manifest.permission.WRITE_CONTACTS),
        ),
        PermissionStatusItem(
          key = "call_log_read",
          permission = Manifest.permission.READ_CALL_LOG,
          titleFr = "Journal d’appels",
          titleEn = "Call Log",
          purposeFr = "Afficher, filtrer et regrouper l’historique d’appels.",
          purposeEn = "Display, filter, and group your call history.",
          granted = granted(Manifest.permission.READ_CALL_LOG),
        ),
        PermissionStatusItem(
          key = "call_phone",
          permission = Manifest.permission.CALL_PHONE,
          titleFr = "Passer des appels",
          titleEn = "Make Phone Calls",
          purposeFr = "Lancer un appel direct sans étape intermédiaire.",
          purposeEn = "Place calls directly in one tap.",
          granted = granted(Manifest.permission.CALL_PHONE),
        ),
        PermissionStatusItem(
          key = "phone_state",
          permission = Manifest.permission.READ_PHONE_STATE,
          titleFr = "État téléphonie & Double SIM",
          titleEn = "Phone State & Dual SIM",
          purposeFr = "Détecter les cartes SIM disponibles sur l’appareil.",
          purposeEn = "Detect available SIM accounts on the device.",
          granted = granted(Manifest.permission.READ_PHONE_STATE),
        ),
        PermissionStatusItem(
          key = "camera",
          permission = Manifest.permission.CAMERA,
          titleFr = "Caméra (Scanner QR)",
          titleEn = "Camera (QR Scanner)",
          purposeFr = "Scanner uniquement les QR codes vCard hors ligne.",
          purposeEn = "Scan vCard QR codes offline.",
          granted = granted(Manifest.permission.CAMERA),
        ),
      )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      items +=
        PermissionStatusItem(
          key = "notifications",
          permission = Manifest.permission.POST_NOTIFICATIONS,
          titleFr = "Notifications locales",
          titleEn = "Local Notifications",
          purposeFr = "Afficher les appels entrants et les rappels de suivi.",
          purposeEn = "Show incoming calls and follow-up reminders.",
          granted = granted(Manifest.permission.POST_NOTIFICATIONS),
        )
    }
    return items
  }
}
