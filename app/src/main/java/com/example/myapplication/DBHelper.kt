package com.example.myapplication

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "app_database.db"
        private const val DATABASE_VERSION = 2

        const val TABLE_USERS = "users"
        const val COLUMN_ID = "id"
        const val COLUMN_EMAIL = "email"
        const val COLUMN_PASSWORD = "password"

        const val TABLE_EVENTS = "events"
        const val EVENT_ID = "event_id"
        const val EVENT_NAME = "event_name"
        const val EVENT_FROM = "event_from"
        const val EVENT_TO = "event_to"
        const val EVENT_USER_ID = "user_id"

        // OTP Table
        const val TABLE_PASSWORD_RESET = "password_reset"
        const val COLUMN_EMAIL_RESET = "email"
        const val COLUMN_OTP = "otp"
        const val COLUMN_TIMESTAMP = "timestamp"
    }

    override fun onCreate(db: SQLiteDatabase?) {
        db?.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_EMAIL TEXT UNIQUE,
                $COLUMN_PASSWORD TEXT
            )
            """.trimIndent()
        )
        db?.execSQL(
            """
            CREATE TABLE $TABLE_EVENTS (
                $EVENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $EVENT_NAME TEXT,
                $EVENT_FROM TEXT,
                $EVENT_TO TEXT,
                $EVENT_USER_ID INTEGER,
                FOREIGN KEY($EVENT_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID)
            )
            """.trimIndent()
        )
        db?.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_PASSWORD_RESET (
                $COLUMN_EMAIL_RESET TEXT PRIMARY KEY,
                $COLUMN_OTP TEXT,
                $COLUMN_TIMESTAMP INTEGER
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db?.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_EVENTS (
                    $EVENT_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $EVENT_NAME TEXT,
                    $EVENT_FROM TEXT,
                    $EVENT_TO TEXT,
                    $EVENT_USER_ID INTEGER,
                    FOREIGN KEY($EVENT_USER_ID) REFERENCES $TABLE_USERS($COLUMN_ID)
                )
                """.trimIndent()
            )
        }
    }

    // --- USERS ---
    fun addUser(email: String, password: String) = writableDatabase.insert(
        TABLE_USERS, null, ContentValues().apply {
            put(COLUMN_EMAIL, email)
            put(COLUMN_PASSWORD, password)
        }
    ) != -1L

    fun checkUser(email: String, password: String): Int? {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COLUMN_ID),
            "$COLUMN_EMAIL=? AND $COLUMN_PASSWORD=?",
            arrayOf(email, password),
            null, null, null
        )
        val userId: Int? = if (cursor.moveToFirst()) {
            cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_ID))
        } else null
        cursor.close()
        db.close()
        return userId
    }

    fun checkUserByEmail(email: String): Boolean {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_USERS,
            arrayOf(COLUMN_ID),
            "$COLUMN_EMAIL = ?",
            arrayOf(email),
            null, null, null
        )
        val exists = cursor.count > 0
        cursor.close()
        db.close()
        return exists
    }

    fun updatePassword(email: String, newPassword: String): Boolean {
        val db = writableDatabase
        val rows = db.update(
            TABLE_USERS,
            ContentValues().apply { put(COLUMN_PASSWORD, newPassword) },
            "$COLUMN_EMAIL = ?",
            arrayOf(email)
        )
        db.close()
        return rows > 0
    }

    // --- OTP ---
    fun saveOTP(email: String, otp: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_EMAIL_RESET, email)
            put(COLUMN_OTP, otp)
            put(COLUMN_TIMESTAMP, System.currentTimeMillis())
        }
        db.insertWithOnConflict(TABLE_PASSWORD_RESET, null, values, SQLiteDatabase.CONFLICT_REPLACE)
        db.close()
    }

    fun verifyOTP(email: String, otp: String): Boolean {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PASSWORD_RESET,
            arrayOf(COLUMN_OTP, COLUMN_TIMESTAMP),
            "$COLUMN_EMAIL_RESET = ?",
            arrayOf(email),
            null, null, null
        )
        var valid = false
        if (cursor.moveToFirst()) {
            val dbOtp = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_OTP))
            val timestamp = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP))
            if (dbOtp == otp && System.currentTimeMillis() - timestamp <= 10 * 60 * 1000) {
                valid = true
            }
        }
        cursor.close()
        db.close()
        return valid
    }

    fun deleteOTP(email: String) {
        val db = writableDatabase
        db.delete(TABLE_PASSWORD_RESET, "$COLUMN_EMAIL_RESET = ?", arrayOf(email))
        db.close()
    }

    // --- EVENTS ---
    fun addEvent(name: String, from: String, to: String, userId: Int) = writableDatabase.insert(
        TABLE_EVENTS, null, ContentValues().apply {
            put(EVENT_NAME, name)
            put(EVENT_FROM, from)
            put(EVENT_TO, to)
            put(EVENT_USER_ID, userId)
        }
    ) != -1L

    fun getEventsByDate(date: String, userId: Int): List<String> {
        val db = readableDatabase
        val events = ArrayList<String>()
        val cursor = db.rawQuery(
            "SELECT $EVENT_ID, $EVENT_NAME, $EVENT_FROM, $EVENT_TO FROM $TABLE_EVENTS WHERE $EVENT_FROM LIKE ? AND $EVENT_USER_ID=?",
            arrayOf("$date%", userId.toString())
        )
        while (cursor.moveToNext()) {
            val id = cursor.getInt(0)
            val name = cursor.getString(1)
            val from = cursor.getString(2)
            val to = cursor.getString(3)
            events.add("$id|$name\nFrom: $from\nTo: $to")
        }
        cursor.close()
        db.close()
        return events
    }

    fun getAllEvents(userId: Int): List<String> {
        val db = readableDatabase
        val events = ArrayList<String>()
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_EVENTS WHERE $EVENT_USER_ID = ?",
            arrayOf(userId.toString())
        )
        while (cursor.moveToNext()) {
            val id = cursor.getInt(cursor.getColumnIndexOrThrow(EVENT_ID))
            val name = cursor.getString(cursor.getColumnIndexOrThrow(EVENT_NAME))
            val from = cursor.getString(cursor.getColumnIndexOrThrow(EVENT_FROM))
            val to = cursor.getString(cursor.getColumnIndexOrThrow(EVENT_TO))
            events.add("$id|$name\nFrom: $from\nTo: $to")
        }
        cursor.close()
        db.close()
        return events
    }
}
