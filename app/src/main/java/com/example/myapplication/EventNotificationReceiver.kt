package com.example.myapplication


import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat // only for builder, can use framework alternative too

class EventNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventTitle = intent.getStringExtra("event_title") ?: "Event Reminder"
        val eventTime = intent.getStringExtra("event_time") ?: ""

        val notification = NotificationCompat.Builder(context, "event_channel")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(eventTitle)
            .setContentText("Event starts at: $eventTime")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}

