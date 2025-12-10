package com.example.myapplication

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.*

object NotificationScheduler {

    fun scheduleEventNotification(
        context: Context,
        eventId: Int,
        title: String,
        calendar: Calendar
    ) {

        val intent = Intent(context, EventNotificationReceiver::class.java)
        intent.putExtra("event_id", eventId)
        intent.putExtra("event_title", title)

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            eventId,  // <-- Unique ID per event
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )
    }
}
