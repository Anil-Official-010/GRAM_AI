package com.gramai.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.gramai.app.utils.PreferenceManager

class OtpVerifyActivity : AppCompatActivity() {

    private lateinit var otp1: EditText
    private lateinit var otp2: EditText
    private lateinit var otp3: EditText
    private lateinit var otp4: EditText
    private lateinit var otp5: EditText
    private lateinit var otp6: EditText
    private lateinit var btnVerify: Button
    private lateinit var tvResend: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvMobile: TextView

    private var mobile: String = ""
    private var expectedOtp = "123456"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_otp_verify)

        mobile = intent.getStringExtra("mobile") ?: ""
        expectedOtp = intent.getStringExtra("otp") ?: "123456"

        otp1 = findViewById(R.id.otp1)
        otp2 = findViewById(R.id.otp2)
        otp3 = findViewById(R.id.otp3)
        otp4 = findViewById(R.id.otp4)
        otp5 = findViewById(R.id.otp5)
        otp6 = findViewById(R.id.otp6)
        btnVerify = findViewById(R.id.btnVerify)
        tvResend = findViewById(R.id.tvResend)
        progressBar = findViewById(R.id.progressBar)
        tvMobile = findViewById(R.id.tvMobile)

        tvMobile.text = formatPhoneNumber(mobile)

        setupOtpAutoMove()
        setupClickListeners()
    }

    private fun formatPhoneNumber(mobile: String): String {
        return if (mobile.length == 10) {
            val firstTwo = mobile.substring(0, 2)
            val lastTwo = mobile.substring(8, 10)
            "+91 $firstTwo******$lastTwo"
        } else {
            "+91 $mobile"
        }
    }

    private fun setupOtpAutoMove() {
        val otpFields = listOf(otp1, otp2, otp3, otp4, otp5, otp6)

        for (i in 0 until otpFields.size - 1) {
            val currentField = otpFields[i]
            val nextField = otpFields[i + 1]

            currentField.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    if (s?.length == 1) {
                        nextField.requestFocus()
                    }
                }
            })
        }
    }

    private fun setupClickListeners() {
        btnVerify.setOnClickListener {
            verifyOtp()
        }

        tvResend.setOnClickListener {
            Toast.makeText(this, "Demo OTP resent: $expectedOtp", Toast.LENGTH_SHORT).show()
        }
    }

    private fun verifyOtp() {
        val enteredOtp = "${otp1.text}${otp2.text}${otp3.text}${otp4.text}${otp5.text}${otp6.text}"

        if (enteredOtp.length != 6) {
            Toast.makeText(this, "Please enter complete OTP", Toast.LENGTH_SHORT).show()
            return
        }

        progressBar.visibility = ProgressBar.VISIBLE
        btnVerify.isEnabled = false

        Handler(Looper.getMainLooper()).postDelayed({
            progressBar.visibility = ProgressBar.GONE
            btnVerify.isEnabled = true

            if (enteredOtp == expectedOtp) {
                Toast.makeText(this, "✅ Login Successful!", Toast.LENGTH_LONG).show()

                val prefs = PreferenceManager(this)
                prefs.saveUser(
                    userId = "user_${System.currentTimeMillis()}",
                    mobile = mobile,
                    villageId = "",
                    villageName = "",
                    pincode = ""
                )

                startActivity(Intent(this, LocationActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "❌ Invalid OTP. Try: $expectedOtp", Toast.LENGTH_SHORT).show()
            }
        }, 500)
    }
}