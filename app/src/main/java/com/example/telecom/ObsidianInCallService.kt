package com.example.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.TelecomManager
import androidx.core.app.NotificationCompat
import com.example.R

class ObsidianInCallService : InCallService() {

  override fun onCreate() {
    super.onCreate()
    CallController.attachService(this)
    ensureChannels()
  }

  override fun onDestroy() {
    CallController.detachService()
    super.onDestroy()
  }

  override fun onCallAdded(call: Call) {
    super.onCallAdded(call)
    val number = call.details?.handle?.schemeSpecificPart.orEmpty()
    val (name, photo) = lookupCaller(number)
    val simLabel = resolveSimLabel(call)
    CallController.onCallAdded(call, name, photo, simLabel)

    if (call.state == Call.STATE_RINGING) {
      postIncomingCallNotification(name ?: number, number)
    } else {
      launchInCallUi()
    }
  }

  override fun onCallRemoved(call: Call) {
    super.onCallRemoved(call)
    getSystemService(NotificationManager::class.java)?.cancel(INCOMING_NOTIFICATION_ID)
    CallController.onCallRemoved(call)
  }

  override fun onCallAudioStateChanged(audioState: CallAudioState?) {
    super.onCallAudioStateChanged(audioState)
    if (audioState != null) {
      CallController.onAudioStateChanged(audioState)
    }
  }

  private fun launchInCallUi() {
    val intent =
      Intent(this, InCallActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
    runCatching { startActivity(intent) }
  }

  private fun postIncomingCallNotification(title: String, number: String) {
    ensureChannels()
    val fullScreenIntent =
      Intent(this, InCallActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
      }
    val fullScreenPending =
      PendingIntent.getActivity(
        this,
        100,
        fullScreenIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val answerIntent =
      Intent(this, CallActionReceiver::class.java).apply { action = CallActionReceiver.ACTION_ANSWER }
    val answerPending =
      PendingIntent.getBroadcast(
        this,
        101,
        answerIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val declineIntent =
      Intent(this, CallActionReceiver::class.java).apply { action = CallActionReceiver.ACTION_DECLINE }
    val declinePending =
      PendingIntent.getBroadcast(
        this,
        102,
        declineIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification: Notification =
      NotificationCompat.Builder(this, CHANNEL_INCOMING_CALL)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentTitle(title.ifBlank { getString(R.string.incall_ringing) })
        .setContentText(number.ifBlank { getString(R.string.unknown_number) })
        .setPriority(NotificationCompat.PRIORITY_MAX)
        .setCategory(NotificationCompat.CATEGORY_CALL)
        .setOngoing(true)
        .setContentIntent(fullScreenPending)
        .setFullScreenIntent(fullScreenPending, true)
        .addAction(0, getString(R.string.incall_decline), declinePending)
        .addAction(0, getString(R.string.incall_answer), answerPending)
        .build()

    getSystemService(NotificationManager::class.java)?.notify(INCOMING_NOTIFICATION_ID, notification)
  }

  private fun lookupCaller(number: String): Pair<String?, String?> {
    if (number.isBlank()) return null to null
    return runCatching {
      val uri =
        android.net.Uri.withAppendedPath(
          ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
          android.net.Uri.encode(number),
        )
      contentResolver
        .query(
          uri,
          arrayOf(
            ContactsContract.PhoneLookup.DISPLAY_NAME,
            ContactsContract.PhoneLookup.PHOTO_URI,
          ),
          null,
          null,
          null,
        )
        ?.use { c ->
          if (c.moveToFirst()) c.getString(0) to c.getString(1) else null to null
        } ?: (null to null)
    }.getOrDefault(null to null)
  }

  private fun resolveSimLabel(call: Call): String? =
    runCatching {
      val handle = call.details?.accountHandle ?: return null
      val tm = getSystemService(TELECOM_SERVICE) as? TelecomManager ?: return null
      tm.getPhoneAccount(handle)?.label?.toString()
    }.getOrNull()

  private fun ensureChannels() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val mgr = getSystemService(NotificationManager::class.java) ?: return
      if (mgr.getNotificationChannel(CHANNEL_INCOMING_CALL) == null) {
        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val channel =
          NotificationChannel(
            CHANNEL_INCOMING_CALL,
            getString(R.string.notif_channel_incoming),
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            setSound(
              ringtoneUri,
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
            )
          }
        mgr.createNotificationChannel(channel)
      }
    }
  }

  companion object {
    const val CHANNEL_INCOMING_CALL = "obsidian_incoming_call"
    const val INCOMING_NOTIFICATION_ID = 4041
  }
}
