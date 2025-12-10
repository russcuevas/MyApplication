package com.example.myapplication

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.*

class AddEventActivity : AppCompatActivity() {

    private var fromCalendar = Calendar.getInstance()
    private var toCalendar = Calendar.getInstance()
    private val dateTimeFormat = SimpleDateFormat("MM/dd/yyyy HH:mm", Locale.getDefault())
    private var userId: Int = -1  // <-- logged-in user ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_event)

        // Get the userId passed from CalendarDashboardActivity
        userId = intent.getIntExtra("USER_ID", -1)
        if (userId == -1) {
            Toast.makeText(this, "User not found!", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val eventNameInput = findViewById<EditText>(R.id.eventNameInput)
        val fromButton = findViewById<Button>(R.id.fromDateButton)
        val toButton = findViewById<Button>(R.id.toDateButton)
        val saveButton = findViewById<Button>(R.id.saveEventButton)
        val backButton = findViewById<Button>(R.id.backButton)

        val db = DBHelper(this)

        backButton.setOnClickListener { finish() }

        // FROM date picker
        fromButton.setOnClickListener {
            showDateTimePicker(fromCalendar) { formatted ->
                fromButton.text = formatted
            }
        }

        // TO date picker
        toButton.setOnClickListener {
            showDateTimePicker(toCalendar) { formatted ->
                toButton.text = formatted
            }
        }

        // Save event
        saveButton.setOnClickListener {
            val name = eventNameInput.text.toString()

            if (name.isEmpty()) {
                Toast.makeText(this, "Enter event name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val from = dateTimeFormat.format(fromCalendar.time)
            val to = dateTimeFormat.format(toCalendar.time)

            if (toCalendar.timeInMillis < fromCalendar.timeInMillis) {
                Toast.makeText(this, "End date cannot be before start date!", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            // Save event for the logged-in user
            val success = db.addEvent(name, from, to, userId)
            if (success) {
                Toast.makeText(this, "Event saved!", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Failed to save event", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showDateTimePicker(calendar: Calendar, callback: (String) -> Unit) {
        DatePickerDialog(
            this,
            { _, year, month, day ->
                calendar.set(year, month, day)

                TimePickerDialog(
                    this,
                    { _, hour, minute ->
                        calendar.set(Calendar.HOUR_OF_DAY, hour)
                        calendar.set(Calendar.MINUTE, minute)
                        calendar.set(Calendar.SECOND, 0)
                        calendar.set(Calendar.MILLISECOND, 0)

                        callback(dateTimeFormat.format(calendar.time))
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    true
                ).show()

            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
}
