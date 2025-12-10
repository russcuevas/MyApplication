package com.example.myapplication

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import java.text.SimpleDateFormat
import java.util.*

class CalendarDashboardActivity : AppCompatActivity() {

    private lateinit var db: DBHelper
    private var userId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar_dashboard)

        userId = intent.getIntExtra("USER_ID", -1)
        if (userId == -1) {
            Toast.makeText(this, "User not found!", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        db = DBHelper(this)

        createNotificationChannels()
        requestNotificationPermissionIfNeeded()

        // 🔥 Ask exact alarm permission BEFORE scheduling
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(AlarmManager::class.java)
            if (!alarmManager.canScheduleExactAlarms()) {
                requestExactAlarmPermission(this)
            }
        }


        val calendarView = findViewById<CalendarView>(R.id.calendarView)
        val addButton = findViewById<ImageButton>(R.id.addEventButton)
        val monthYearLabel = findViewById<TextView>(R.id.monthYearLabel)
        val logoutButton = findViewById<ImageButton>(R.id.logoutButton)

        val eventTitle = findViewById<TextView>(R.id.eventTitle)
        val eventFrom = findViewById<TextView>(R.id.eventFrom)
        val eventTo = findViewById<TextView>(R.id.eventTo)
        val eventList = findViewById<TextView>(R.id.eventList)

        val today = Calendar.getInstance()
        monthYearLabel.text = "${today.get(Calendar.MONTH) + 1}/${today.get(Calendar.YEAR)}"

        displayEventDatesForMonth(today.get(Calendar.YEAR), today.get(Calendar.MONTH), eventList)

        logoutButton.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }


        addButton.setOnClickListener {
            val addIntent = Intent(this, AddEventActivity::class.java)
            addIntent.putExtra("USER_ID", userId) // pass logged-in user ID
            startActivity(addIntent)
        }


        monthYearLabel.setOnClickListener {
            val dialog = DatePickerDialog(
                this,
                { _, year, month, day ->
                    val cal = Calendar.getInstance()
                    cal.set(year, month, day)
                    calendarView.date = cal.timeInMillis

                    monthYearLabel.text = "${month + 1}/$year"
                    loadEventsForDate(year, month, day, eventTitle, eventFrom, eventTo, eventList)
                    displayEventDatesForMonth(year, month, eventList)
                },
                today.get(Calendar.YEAR),
                today.get(Calendar.MONTH),
                today.get(Calendar.DAY_OF_MONTH)
            )
            dialog.show()
        }

        calendarView.setOnDateChangeListener { _, year, month, day ->
            monthYearLabel.text = "${month + 1}/$year"
            loadEventsForDate(year, month, day, eventTitle, eventFrom, eventTo, eventList)
            displayEventDatesForMonth(year, month, eventList)
        }
    }


    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            // Channel for event reminders (AlarmManager → Broadcast → Notification)
            val reminderChannel = NotificationChannel(
                "eventReminderChannel",
                "Event Reminder Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Used for reminding users about scheduled events"
            }

            // Channel for events starting right now
            val eventChannel = NotificationChannel(
                "event_channel",
                "Event Start Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Used when an event starts right now"
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(reminderChannel)
            manager.createNotificationChannel(eventChannel)
        }
    }


    private fun loadEventsForDate(
        year: Int,
        month: Int,
        day: Int,
        eventTitle: TextView,
        eventFrom: TextView,
        eventTo: TextView,
        eventList: TextView
    ) {
        val dateStr = String.format("%02d/%02d/%04d", month + 1, day, year)
        val events = db.getEventsByDate(dateStr, userId) // pass userId to fetch only user's events

        if (events.isEmpty()) {
            eventTitle.text = "No events for this day"
            eventFrom.text = ""
            eventTo.text = ""
            return
        }

        val lines = events[0].split("\n")
        val eventName = lines[0]
        val fromRaw = lines[1].removePrefix("From: ").trim()
        val toRaw = lines[2].removePrefix("To: ").trim()

        val inputFormat = SimpleDateFormat("MM/dd/yyyy HH:mm", Locale.getDefault())
        val outputTime = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val outputDate = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())

        val fromDate = inputFormat.parse(fromRaw)
        val toDate = inputFormat.parse(toRaw)

        eventTitle.text = eventName
        eventFrom.text = "From: ${outputDate.format(fromDate!!)} ${outputTime.format(fromDate)}"
        eventTo.text = "To: ${outputDate.format(toDate!!)} ${outputTime.format(toDate)}"
    }

    private fun displayEventDatesForMonth(year: Int, month: Int, eventList: TextView) {
        val events = db.getAllEvents(userId) // only current user's events
        val sdf = SimpleDateFormat("MM/dd/yyyy HH:mm", Locale.getDefault())
        val calendar = Calendar.getInstance()

        val daysWithEvents = mutableSetOf<Int>()
        for (event in events) {
            val lines = event.split("\n")
            if (lines.size < 3) continue

            val fromRaw = lines[1].removePrefix("From: ").trim()
            val date = sdf.parse(fromRaw) ?: continue

            calendar.time = date
            if (calendar.get(Calendar.YEAR) == year && calendar.get(Calendar.MONTH) == month) {
                daysWithEvents.add(calendar.get(Calendar.DAY_OF_MONTH))
            }
        }

        if (daysWithEvents.isEmpty()) {
            eventList.text = "No events for this month"
        } else {
            val monthName = SimpleDateFormat("MMM", Locale.getDefault())
            val displayMonth = monthName.format(Calendar.getInstance().apply { set(year, month, 1) }.time)

            // Build display string combining "*" highlight and "Month Day - Has event"
            val displayText = daysWithEvents.sorted().joinToString("\n") { day ->
                "$displayMonth $day * - Has event"
            }

            eventList.text = displayText
        }
    }



    // ---------------- Permissions & Alarm ------------------

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
    }

    fun requestExactAlarmPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = "package:${context.packageName}".toUri()
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()

        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                // 🔥 Only schedule after permission is granted
                scheduleAllFutureNotifications()
            }
        } else {
            scheduleAllFutureNotifications()
        }
    }

    fun scheduleEventNotification(context: Context, eventId: Int, eventName: String, eventTime: String, calendar: Calendar) {

        if (calendar.timeInMillis <= System.currentTimeMillis()) return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val requestCode = (eventId.toString() + eventTime).hashCode()

        val intent = Intent(context, EventReminderReceiver::class.java).apply {
            putExtra("eventId", eventId)
            putExtra("eventName", eventName)
            putExtra("USER_ID", userId) // ← important fix
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            pendingIntent
        )
    }

    fun scheduleAllFutureNotifications() {
        val sdf = SimpleDateFormat("MM/dd/yyyy HH:mm", Locale.getDefault())
        val events = db.getAllEvents(userId)

        for (event in events) {
            val lines = event.split("\n")
            if (lines.size < 3) continue

            val idWithName = lines[0] // "id|EventName"
            val split = idWithName.split("|")
            if (split.size < 2) continue

            val id = split[0].toIntOrNull() ?: continue
            val name = split[1]
            val fromRaw = lines[1].removePrefix("From: ").trim()

            val date = sdf.parse(fromRaw)
            if (date != null) {
                val cal = Calendar.getInstance()
                cal.time = date

                scheduleEventNotification(this, id, name, fromRaw, cal)
            }
        }
    }
}
