package com.example.reminders

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.LocalDataRepository
import com.example.data.local.ObsidianDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
    if (reminderId <= 0L) return

    when (intent.action) {
      ReminderScheduler.ACTION_SHOW_REMINDER -> {
        val contactName = intent.getStringExtra(ReminderScheduler.EXTRA_CONTACT_NAME).orEmpty()
        val phoneNumber = intent.getStringExtra(ReminderScheduler.EXTRA_PHONE_NUMBER).orEmpty()
        val note = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE).orEmpty()
        showNotification(context, reminderId, contactName, phoneNumber, note)
      }
      ReminderScheduler.ACTION_COMPLETE_REMINDER -> {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
          try {
            val repo = LocalDataRepository(ObsidianDatabase.getInstance(context))
            repo.setReminderCompleted(reminderId, true)
            context.getSystemService(NotificationManager::class.java)?.cancel(reminderId.toInt())
          } finally {
            pendingResult.finish()
          }
        }
      }
      ReminderScheduler.ACTION_SNOOZE_REMINDER -> {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
          try {
            val repo = LocalDataRepository(ObsidianDatabase.getInstance(context))
            val existing = repo.getReminderById(reminderId)
            if (existing != null) {
              val nextTime = System.currentTimeMillis() + 3_600_000L
              repo.rescheduleReminder(reminderId, nextTime)
              ReminderScheduler.schedule(
                context,
                reminderId,
                existing.contactName,
                existing.phoneNumber,
                existing.note,
                nextTime,
              )
            }
            context.getSystemService(NotificationManager::class.java)?.cancel(reminderId.toInt())
          } finally {
            pendingResult.finish()
          }
        }
      }
    }
  }

  private fun showNotification(
    context: Context,
    reminderId: Long,
    contactName: String,
    phoneNumber: String,
    note: String,
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
      PackageManager.PERMISSION_GRANTED
    ) {
      return
    }
    ReminderScheduler.ensureChannel(context)

    val title = contactName.ifBlank { phoneNumber }
    val body =
      buildString {
        if (contactName.isNotBlank() && phoneNumber.isNotBlank()) append(phoneNumber)
        if (note.isNotBlank()) {
          if (isNotEmpty()) append(" · ")
          append(note)
        }
      }.ifBlank { context.getString(R.string.tools_reminders) }

    val openIntent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra("open_tab", "reminders")
      }
    val openPending =
      PendingIntent.getActivity(
        context,
        reminderId.toInt(),
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val dialIntent =
      Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phoneNumber, null)).apply {
        setPackage(context.packageName)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    val dialPending =
      PendingIntent.getActivity(
        context,
        (reminderId * 10 + 1).toInt(),
        dialIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val completeIntent =
      Intent(context, ReminderReceiver::class.java).apply {
        action = ReminderScheduler.ACTION_COMPLETE_REMINDER
        putExtra(ReminderScheduler.EXTRA_REMINDER_ID, reminderId)
      }
    val completePending =
      PendingIntent.getBroadcast(
        context,
        (reminderId * 10 + 2).toInt(),
        completeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val snoozeIntent =
      Intent(context, ReminderReceiver::class.java).apply {
        action = ReminderScheduler.ACTION_SNOOZE_REMINDER
        putExtra(ReminderScheduler.EXTRA_REMINDER_ID, reminderId)
      }
    val snoozePending =
      PendingIntent.getBroadcast(
        context,
        (reminderId * 10 + 3).toInt(),
        snoozeIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification =
      NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title)
        .setContentText(body)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(openPending)
        .addAction(0, context.getString(R.string.action_call), dialPending)
        .addAction(0, context.getString(R.string.reminders_snooze_1h), snoozePending)
        .addAction(0, context.getString(R.string.reminders_complete), completePending)
        .build()

    context.getSystemService(NotificationManager::class.java)?.notify(reminderId.toInt(), notification)
  }
}
