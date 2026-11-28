package com.example.telecom

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CallActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    when (intent.action) {
      ACTION_ANSWER -> {
        CallController.answer()
        context.getSystemService(NotificationManager::class.java)
          ?.cancel(ObsidianInCallService.INCOMING_NOTIFICATION_ID)
        context.startActivity(
          Intent(context, InCallActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
          },
        )
      }
      ACTION_DECLINE -> {
        CallController.rejectOrDisconnect()
        context.getSystemService(NotificationManager::class.java)
          ?.cancel(ObsidianInCallService.INCOMING_NOTIFICATION_ID)
      }
    }
  }

  companion object {
    const val ACTION_ANSWER = "com.example.telecom.ACTION_ANSWER"
    const val ACTION_DECLINE = "com.example.telecom.ACTION_DECLINE"
  }
}
