package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class VerifyOtpActivity : AppCompatActivity() {

    private lateinit var db: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_verify_otp)

        db = DBHelper(this)

        val otpInput = findViewById<EditText>(R.id.otpInput)
        val verifyButton = findViewById<Button>(R.id.verifyButton)

        val email = intent.getStringExtra("EMAIL")

        verifyButton.setOnClickListener {
            val otpEntered = otpInput.text.toString().trim()
            if (db.verifyOTP(email!!, otpEntered)) {
                db.deleteOTP(email)
                val intent = Intent(this, ResetPasswordActivity::class.java)
                intent.putExtra("EMAIL", email)
                startActivity(intent)
                finish()
            } else {
                Toast.makeText(this, "Invalid or expired OTP", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
