package com.gramai.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.gramai.app.utils.PreferenceManager

class SplashActivity : AppCompatActivity() {

    private lateinit var progressBar: ProgressBar
    private lateinit var tvLoadingStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        progressBar = findViewById(R.id.progressBar)
        tvLoadingStatus = findViewById(R.id.tvLoadingStatus)

        // Logo bounce/overshoot animation
        val ivLogo: ImageView = findViewById(R.id.ivLogo)
        ivLogo.alpha = 0f
        ivLogo.scaleX = 0.4f
        ivLogo.scaleY = 0.4f
        ivLogo.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(1600)
            .setInterpolator(android.view.animation.OvershootInterpolator(1.4f))
            .start()

        simulateLoading()

        // Request SMS permission after loading
        requestSmsPermission()
    }

    private fun simulateLoading() {
        val statuses = arrayOf(
            "Loading AI Model...",
            "Initializing Scam Detector...",
            "Loading Language Support...",
            "Almost Ready...",
            "Starting GramAI..."
        )

        var index = 0

        Handler(Looper.getMainLooper()).post(object : Runnable {
            override fun run() {
                if (index < statuses.size) {
                    tvLoadingStatus.text = statuses[index]
                    index++
                    Handler(Looper.getMainLooper()).postDelayed(this, 800)
                } else {
                    goToNextScreen()
                }
            }
        })
    }

    private fun goToNextScreen() {
        val prefs = PreferenceManager(this)
        if (prefs.isLoggedIn()) {
            startActivity(Intent(this, DashboardActivity::class.java))
        } else {
            startActivity(Intent(this, OtpLoginActivity::class.java))
        }
        finish()
    }

    private fun requestSmsPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
            != PackageManager.PERMISSION_GRANTED) {

            // Should we show an explanation?
            if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.RECEIVE_SMS)) {
                Toast.makeText(this, "GramAI needs SMS permission to block scam messages", Toast.LENGTH_LONG).show()
            }

            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECEIVE_SMS),
                1002
            )
        } else {
            Toast.makeText(this, "✅ SMS Protection Active!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            1002 -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "✅ SMS Protection Activated! Scam messages will be blocked.", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "⚠️ SMS Protection Disabled. Enable to block scam messages.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }
}