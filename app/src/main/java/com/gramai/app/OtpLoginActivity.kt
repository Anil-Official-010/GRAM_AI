package com.gramai.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class OtpLoginActivity : AppCompatActivity() {

    private lateinit var etMobile: EditText
    private lateinit var btnGetOtp: Button
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp_login)

        etMobile = findViewById(R.id.etMobile)
        btnGetOtp = findViewById(R.id.btnGetOtp)
        progressBar = findViewById(R.id.progressBar)

        // Animate login logo
        val ivLoginLogo = findViewById<android.widget.ImageView>(R.id.ivLoginLogo)
        ivLoginLogo.alpha = 0f
        ivLoginLogo.scaleX = 0.5f
        ivLoginLogo.scaleY = 0.5f
        ivLoginLogo.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(1200)
            .setInterpolator(android.view.animation.DecelerateInterpolator())
            .start()

        btnGetOtp.setOnClickListener {
            val mobile = etMobile.text.toString().trim()

            if (mobile.isEmpty()) {
                Toast.makeText(this, "Please enter mobile number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (mobile.length != 10) {
                Toast.makeText(this, "Please enter valid 10 digit number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Check and request SEND_SMS permission dynamically
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.SEND_SMS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, arrayOf(android.Manifest.permission.SEND_SMS), 101)
                // Continue to send otp so that fallback always works
                sendOtp(mobile)
            } else {
                sendOtp(mobile)
            }
        }
    }

    private fun sendOtp(mobile: String) {
        progressBar.visibility = ProgressBar.VISIBLE
        btnGetOtp.isEnabled = false

        val randomOtp = (100000..999999).random().toString()

        Handler(Looper.getMainLooper()).postDelayed({
            progressBar.visibility = ProgressBar.GONE
            btnGetOtp.isEnabled = true

            // Attempt to send real SMS via Sim cellular connection
            try {
                val smsManager = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    getSystemService(android.telephony.SmsManager::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    android.telephony.SmsManager.getDefault()
                }
                smsManager.sendTextMessage(mobile, null, "[GramAI] Your Verification OTP is: $randomOtp. Please do not share this code.", null, null)
                Toast.makeText(this, "📱 Real OTP sent successfully to $mobile!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                e.printStackTrace()
                android.util.Log.d("OtpLogin", "Cellular SMS Send failed: ${e.message}")
            }

            // Universal toast fallback displaying generated code for easy demo login
            Toast.makeText(this, "📱 OTP: $randomOtp sent to $mobile", Toast.LENGTH_LONG).show()

            val intent = Intent(this, OtpVerifyActivity::class.java)
            intent.putExtra("mobile", mobile)
            intent.putExtra("otp", randomOtp)
            startActivity(intent)
        }, 500)
    }
}