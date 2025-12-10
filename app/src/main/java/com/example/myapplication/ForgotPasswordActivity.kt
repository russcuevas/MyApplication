package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.os.StrictMode
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.Properties
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var db: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        db = DBHelper(this)

        val emailInput = findViewById<EditText>(R.id.emailInput)
        val resetButton = findViewById<Button>(R.id.resetButton)
        val backButton = findViewById<Button>(R.id.backButton)

        backButton.setOnClickListener { finish() }

        resetButton.setOnClickListener {
            val email = emailInput.text.toString().trim()
            if (email.isEmpty()) {
                Toast.makeText(this, "Please enter your email", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (!db.checkUserByEmail(email)) {
                Toast.makeText(this, "Email not registered", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val otp = (100000..999999).random().toString()
            db.saveOTP(email, otp)

            // Send email in a background thread
            Thread {
                try {
                    sendOtpEmail(email, otp)

                    // Back to main thread to update UI
                    runOnUiThread {
                        Toast.makeText(this, "OTP sent to $email", Toast.LENGTH_LONG).show()

                        // Only now go to VerifyOtpActivity
                        val intent = Intent(this, VerifyOtpActivity::class.java)
                        intent.putExtra("EMAIL", email)
                        startActivity(intent)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    runOnUiThread {
                        Toast.makeText(this, "Failed to send OTP: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }.start()
        }
    }

    private fun sendOtpEmail(toEmail: String, otp: String) {
        // Allow network on main thread (for testing only)
        val policy = StrictMode.ThreadPolicy.Builder().permitAll().build()
        StrictMode.setThreadPolicy(policy)

        val username = "ibayanmataasnakahoy2025@gmail.com"       // Replace with your Gmail
        val password = "telpdsndlbntyjty"          // Gmail App Password if 2FA enabled

        val props = Properties().apply {
            put("mail.smtp.auth", "true")
            put("mail.smtp.starttls.enable", "true")
            put("mail.smtp.host", "smtp.gmail.com")
            put("mail.smtp.port", "587")
        }

        try {
            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(username, password)
                }
            })

            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(username))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail))
                subject = "OTP for Password Reset"
                setText("Your OTP is: $otp")
            }

            Transport.send(message)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Failed to send OTP", Toast.LENGTH_SHORT).show()
        }
    }
}
