package com.gramai.app

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.gramai.app.utils.PreferenceManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.gramai.app.utils.MediaScanner

class DashboardActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var tvVillageName: TextView
    private lateinit var tvLanguage: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        bottomNavigation = findViewById(R.id.bottomNavigation)
        tvVillageName = findViewById(R.id.tvVillageName)
        tvLanguage = findViewById(R.id.tvLanguage)

        // Animate Header Logo
        val ivHeaderLogo = findViewById<android.widget.ImageView>(R.id.ivHeaderLogo)
        ivHeaderLogo.alpha = 0f
        ivHeaderLogo.rotation = -90f
        ivHeaderLogo.animate()
            .alpha(1f)
            .rotation(0f)
            .setDuration(1000)
            .start()

        val prefs = PreferenceManager(this)
        val villageName = prefs.getVillageName().ifEmpty { "Rampur" }
        tvVillageName.text = villageName
        
        val currentLang = prefs.getLanguage()
        val langName = when (currentLang) {
            "hi" -> "हिंदी"
            "kn" -> "ಕನ್ನಡ"
            "mr" -> "मराठी"
            "bn" -> "বাংলা"
            "te" -> "తెలుగు"
            "ta" -> "தமிழ்"
            else -> "English"
        }
        tvLanguage.text = langName

        // Automated Community Alerts: Subscribe to the village's shared alert channel
        val villageId = prefs.getVillageId()
        if (villageId.isNotEmpty()) {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("village_$villageId")
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        android.util.Log.d("DashboardActivity", "Successfully connected to community channel: village_$villageId")
                    }
                }
        }

        handleIntent(intent)

        if (savedInstanceState == null && intent.action != Intent.ACTION_SEND) {
            loadFragment(HomeFragment())
        }

        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    loadFragment(HomeFragment())
                    true
                }
                R.id.nav_stats -> {
                    loadFragment(StatsFragment())
                    true
                }
                R.id.nav_social_agent -> {
                    loadFragment(SocialAgentFragment())
                    true
                }
                R.id.nav_profile -> {
                    loadFragment(ProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkNotificationPermission()
    }

    private fun checkNotificationPermission() {
        val enabledListeners = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(this)
        if (!enabledListeners.contains(packageName)) {
            com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Notification Access Required")
                .setMessage("To automatically scan incoming SMS, MMS, and RCS messages from your messaging apps, GramAI needs Notification Access.\n\nPlease enable 'GramAI Notification Shield' on the next screen.")
                .setPositiveButton("Enable") { _, _ ->
                    startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
                .setNegativeButton("Later", null)
                .show()
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        if (Intent.ACTION_SEND == intent.action && intent.type != null) {
            val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (uri != null) {
                Toast.makeText(this, "Scanning secure document locally...", Toast.LENGTH_SHORT).show()
                val scanner = MediaScanner(this)
                val scamDetector = ScamDetector(this)
                
                val onResult = { text: String ->
                    val isScam = scamDetector.isScam(text)
                    if (isScam) {
                        Toast.makeText(this, "SCAM DETECTED in the shared document!", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "Document looks safe.", Toast.LENGTH_SHORT).show()
                    }
                    scamDetector.close()
                }
                
                val onError = { e: Exception ->
                    Toast.makeText(this, "Failed to scan document: ${e.message}", Toast.LENGTH_SHORT).show()
                    scamDetector.close()
                }

                if (intent.type?.startsWith("image/") == true) {
                    scanner.scanImage(uri, onResult, onError)
                } else if (intent.type == "application/pdf") {
                    scanner.scanPdf(uri, onResult, onError)
                }
            }
        }
    }
}