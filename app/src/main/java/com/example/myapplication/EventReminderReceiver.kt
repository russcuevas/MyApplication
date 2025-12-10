package com.example.myapplication

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

class EventReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val eventId = intent?.getIntExtra("eventId", -1) ?: -1
        val userId = intent?.getIntExtra("USER_ID", -1) ?: -1

        if (userId == -1) return  // No valid user

        val db = DBHelper(context)

        // Fetch events for this user only
        val events = db.getAllEvents(userId)
        val matchedEvent = events.firstOrNull { it.startsWith("$eventId|") }

        val eventName = intent?.getStringExtra("eventName") ?: "Event"
        var eventFromTime = "Unknown From"
        var eventToTime = "Unknown To"

        matchedEvent?.let {
            val lines = it.split("\n")
            if (lines.size >= 3) {
                eventFromTime = lines[1].removePrefix("From: ").trim()
                eventToTime = lines[2].removePrefix("To: ").trim()
            }
        }

        val builder = NotificationCompat.Builder(context, "eventReminderChannel")
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Event Reminder")
            .setContentText("$eventName — From: $eventFromTime To: $eventToTime")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(System.currentTimeMillis().toInt(), builder.build())
    }

}
