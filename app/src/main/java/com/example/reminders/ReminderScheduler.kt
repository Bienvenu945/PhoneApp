package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R

object ReminderScheduler {
  const val CHANNEL_ID = "obsidian_follow_up_reminders"
  const val ACTION_SHOW_REMINDER = "com.example.reminders.SHOW_REMINDER"
  const val ACTION_COMPLETE_REMINDER = "com.example.reminders.COMPLETE_REMINDER"
  const val ACTION_SNOOZE_REMINDER = "com.example.reminders.SNOOZE_REMINDER"
  const val EXTRA_REMINDER_ID = "extra_reminder_id"
  const val EXTRA_CONTACT_NAME = "extra_contact_name"
  const val EXTRA_PHONE_NUMBER = "extra_phone_number"
  const val EXTRA_NOTE = "extra_note"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java)
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_reminders),
            NotificationManager.IMPORTANCE_HIGH,
          )
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun schedule(
    context: Context,
    reminderId: Long,
    contactName: String,
    phoneNumber: String,
    note: String,
    dueAtMillis: Long,
  ) {
    ensureChannel(context)
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent =
      Intent(context, ReminderReceiver::class.java).apply {
        action = ACTION_SHOW_REMINDER
        putExtra(EXTRA_REMINDER_ID, reminderId)
        putExtra(EXTRA_CONTACT_NAME, contactName)
        putExtra(EXTRA_PHONE_NUMBER, phoneNumber)
        putExtra(EXTRA_NOTE, note)
      }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        reminderId.toInt(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val triggerAt = maxOf(dueAtMillis, System.currentTimeMillis() + 1_000L)
    try {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    } catch (_: SecurityException) {
      alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
    }
  }

  fun cancel(context: Context, reminderId: Long) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val intent = Intent(context, ReminderReceiver::class.java).apply { action = ACTION_SHOW_REMINDER }
    val pendingIntent =
      PendingIntent.getBroadcast(
        context,
        reminderId.toInt(),
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
    if (pendingIntent != null) {
      alarmManager.cancel(pendingIntent)
    }
    val nm = context.getSystemService(NotificationManager::class.java)
    nm?.cancel(reminderId.toInt())
  }
}
