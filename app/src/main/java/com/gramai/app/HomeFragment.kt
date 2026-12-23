package com.gramai.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.gramai.app.data.ScamDatabase
import com.gramai.app.utils.PreferenceManager
import java.text.SimpleDateFormat
import java.util.*

class HomeFragment : Fragment() {

    private lateinit var etMessage: EditText
    private lateinit var btnCheck: Button
    private lateinit var tvResult: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvScamsBlocked: TextView
    private lateinit var tvMessagesScanned: TextView
    private lateinit var tvMemberCount: TextView
    private lateinit var llAlerts: LinearLayout
    private lateinit var llScannedNotifications: LinearLayout
    private lateinit var btnPushNotification: View
    private lateinit var btnPoliceReport: View
    private lateinit var btnBroadcastLogs: View
    private lateinit var btnSocialAgent: View
    private lateinit var scamDatabase: ScamDatabase
    private lateinit var btnSpeak: Button
    private var voiceHelper: com.gramai.app.utils.VoiceHelper? = null

    private var scamsBlocked = 0
    private var messagesScanned = 0
    private val scamAlerts = mutableListOf<ScamAlert>()

    companion object {
        private const val SPEECH_REQUEST_CODE = 102
    }

    data class ScamAlert(val message: String, val scamType: String, val time: String)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Initialize all views
        etMessage = view.findViewById(R.id.etMessage)
        btnCheck = view.findViewById(R.id.btnCheck)
        tvResult = view.findViewById(R.id.tvResult)
        progressBar = view.findViewById(R.id.progressBar)
        tvScamsBlocked = view.findViewById(R.id.tvScamsBlocked)
        tvMessagesScanned = view.findViewById(R.id.tvMessagesScanned)
        tvMemberCount = view.findViewById(R.id.tvMemberCount)
        llAlerts = view.findViewById(R.id.llAlerts)
        llScannedNotifications = view.findViewById(R.id.llScannedNotifications)
        btnPushNotification = view.findViewById(R.id.btnPushNotification)
        btnPoliceReport = view.findViewById(R.id.btnPoliceReport)
        btnBroadcastLogs = view.findViewById(R.id.btnBroadcastLogs)
        btnSpeak = view.findViewById(R.id.btnSpeak)
        btnSocialAgent = view.findViewById(R.id.btnSocialAgent)

        // Initialize database and voice helper
        scamDatabase = ScamDatabase(requireContext())
        voiceHelper = com.gramai.app.utils.VoiceHelper(requireContext())

        val prefs = PreferenceManager(requireContext())
        tvMemberCount.text = "1500" // Updated to match village selection demo
        messagesScanned = prefs.getMessagesScanned()

        // Load blocked scams from database
        loadBlockedScams()
        loadScannedNotifications()
        updateStats()

        // Check button click listener
        btnCheck.setOnClickListener {
            val message = etMessage.text.toString().trim()
            if (message.isNotEmpty()) {
                detectScam(message)
            } else {
                Toast.makeText(requireContext(), "Please enter a message", Toast.LENGTH_SHORT).show()
            }
        }

        // Voice Scan click listener
        btnSpeak.setOnClickListener {
            startSpeechToText()
        }

        // Push Notification button click listener
        btnPushNotification.setOnClickListener {
            startActivity(Intent(requireContext(), PushNotificationActivity::class.java))
        }

        // Police Report button click listener
        btnPoliceReport.setOnClickListener {
            startActivity(Intent(requireContext(), PoliceReportActivity::class.java))
        }

        // Broadcast logs button click listener
        btnBroadcastLogs.setOnClickListener {
            startActivity(Intent(requireContext(), BroadcastLogsActivity::class.java))
        }

        // Social Agent button click listener
        btnSocialAgent.setOnClickListener {
            val dashboard = activity as? DashboardActivity
            dashboard?.findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigation)?.selectedItemId = R.id.nav_social_agent
        }

        // Register broadcast receiver for real-time updates
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == "SCAM_BLOCKED" || intent?.action == "NEW_SCAM_ALERT") {
                    loadBlockedScams()
                    loadScannedNotifications()
                    updateStats()
                }
            }
        }
        LocalBroadcastManager.getInstance(requireContext()).registerReceiver(receiver, IntentFilter("SCAM_BLOCKED"))
        LocalBroadcastManager.getInstance(requireContext()).registerReceiver(receiver, IntentFilter("NEW_SCAM_ALERT"))
    }

    private fun loadBlockedScams() {
        val blockedScams = scamDatabase.getRecentScams(10)
        scamAlerts.clear()
        for (scam in blockedScams) {
            val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val time = timeFormat.format(Date(scam.timestamp))
            scamAlerts.add(ScamAlert(scam.message.take(50) + "...", scam.scamType, time))
        }
        updateAlertsList()
    }

    private fun detectScam(message: String) {
        progressBar.visibility = View.VISIBLE
        btnCheck.isEnabled = false
        tvResult.text = ""

        Handler(Looper.getMainLooper()).postDelayed({
            val result = detectWithRules(message)
            progressBar.visibility = View.GONE
            btnCheck.isEnabled = true

            val percent = (result.confidence * 100).toInt()
            if (result.isScam) {
                tvResult.text = "⚠️ SCAM DETECTED!\nType: ${result.scamType}\nConfidence: $percent%"
                tvResult.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger))
                scamsBlocked++
                tvScamsBlocked.text = scamsBlocked.toString()

                // Trigger voice warning in user's selected village language
                val currentLang = PreferenceManager(requireContext()).getLanguage()
                voiceHelper?.speakWarning(result.scamType, "App Scan", message, currentLang)

                // Also save to database
                val scam = ScamDatabase.BlockedScam(
                    id = UUID.randomUUID().toString(),
                    message = message,
                    sender = null,
                    scamType = result.scamType,
                    confidence = result.confidence,
                    timestamp = System.currentTimeMillis(),
                    isBlocked = true
                )
                scamDatabase.saveBlockedScam(scam)
                loadBlockedScams()
            } else {
                tvResult.text = "✅ Message appears safe\nConfidence: ${100 - percent}%"
                tvResult.setTextColor(ContextCompat.getColor(requireContext(), R.color.success))
            }

            messagesScanned++
            tvMessagesScanned.text = messagesScanned.toString()
            PreferenceManager(requireContext()).setMessagesScanned(messagesScanned)
        }, 500)
    }

    private fun detectWithRules(message: String): DetectionResult {
        val lowerMsg = message.lowercase()
        
        // 1. Check for highly dangerous high risk phrases
        val highRiskPhrases = listOf(
            "kyc", "केवाईसी", "aadhaar", "pan card", "pancard", "update kyc",
            "lottery winner", "won lottery", "cash prize", "cash reward", "crore",
            "unpaid bill", "electricity bill", "power disconnected", "power disconnect",
            "account suspended", "account blocked", "verify account", "bank blocked",
            "part time job", "part-time job", "work from home job", "free gift", "free reward",
            "ancient coin", "old coin", "coin buyer", "antique coin", "lakhs for coin",
            "hacker", "hacked your", "got your information", "leak your info", "pay ransom",
            "credit card", "card limit", "cvv", "card block", "creditcard"
        )
        
        var isHighRiskMatch = false
        for (phrase in highRiskPhrases) {
            if (lowerMsg.contains(phrase)) {
                isHighRiskMatch = true
                break
            }
        }

        // 1.5 Malicious file extensions in links (Flag instantly)
        val hasMaliciousFile = (lowerMsg.contains(".apk") || lowerMsg.contains(".pdf") || lowerMsg.contains(".zip") || lowerMsg.contains(".exe")) &&
                               (lowerMsg.contains("http") || lowerMsg.contains("https") || lowerMsg.contains("www.") || lowerMsg.contains("drive.google"))

        // 2. Standard scam keywords
        val scamKeywords = listOf(
            "winner", "won", "prize", "gift", "reward", "free", "cash", "claim", 
            "congratulations", "blocked", "suspend", "expire", "otp", "verify", 
            "bank", "account", "card", "loan", "job", "offer", "salary", "click", 
            "urgent", "लॉटरी", "केवाईसी"
        )
        
        var matchCount = 0
        for (keyword in scamKeywords) {
            if (lowerMsg.contains(keyword)) matchCount++
        }

        val hasLink = lowerMsg.contains("http") || lowerMsg.contains("https") || 
                      lowerMsg.contains("bit.ly") || lowerMsg.contains("tinyurl") ||
                      lowerMsg.contains(".com/") || lowerMsg.contains(".in/")

        val isScam = isHighRiskMatch || hasMaliciousFile || (hasLink && matchCount >= 1) || matchCount >= 2
        
        // Determine confidence
        val confidence = when {
            isHighRiskMatch || hasMaliciousFile -> 0.95
            hasLink && matchCount >= 1 -> 0.90
            matchCount >= 2 -> 0.85
            matchCount == 1 -> 0.45
            else -> 0.10
        }

        val scamType = when {
            hasMaliciousFile -> "Malicious File"
            lowerMsg.contains("ancient coin") || lowerMsg.contains("old coin") || lowerMsg.contains("coin buyer") -> "Ancient Coin Scam"
            lowerMsg.contains("hacker") || lowerMsg.contains("hacked your") || lowerMsg.contains("got your information") -> "Hacker Extortion"
            lowerMsg.contains("credit card") || lowerMsg.contains("card limit") || lowerMsg.contains("cvv") -> "Credit Card Scam"
            lowerMsg.contains("kyc") || lowerMsg.contains("aadhaar") || lowerMsg.contains("केवाईसी") -> "KYC Scam"
            lowerMsg.contains("lottery") || lowerMsg.contains("winner") || lowerMsg.contains("prize") || lowerMsg.contains("crore") || lowerMsg.contains("won") -> "Lottery Scam"
            lowerMsg.contains("bank") || lowerMsg.contains("account") || lowerMsg.contains("loan") || lowerMsg.contains("bill") || lowerMsg.contains("electricity") -> "Banking Scam"
            lowerMsg.contains("job") || lowerMsg.contains("salary") || lowerMsg.contains("offer") || lowerMsg.contains("part time") || lowerMsg.contains("work from home") -> "Job Scam"
            lowerMsg.contains("otp") || lowerMsg.contains("verify") || lowerMsg.contains("password") -> "OTP Scam"
            else -> "Suspicious Message"
        }

        return DetectionResult(isScam, confidence, scamType)
    }

    private fun updateAlertsList() {
        llAlerts.removeAllViews()
        for (alert in scamAlerts) {
            val view = layoutInflater.inflate(android.R.layout.simple_list_item_2, llAlerts, false)
            val text1 = view.findViewById<TextView>(android.R.id.text1)
            val text2 = view.findViewById<TextView>(android.R.id.text2)

            text1.text = "⚠️ ${alert.scamType} - ${alert.message}"
            text1.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger))
            text1.textSize = 14f

            text2.text = alert.time
            text2.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
            text2.textSize = 12f

            llAlerts.addView(view)
        }
    }

    private fun updateStats() {
        val totalScams = scamDatabase.getTotalScamsBlocked()
        tvScamsBlocked.text = totalScams.toString()
        tvMessagesScanned.text = messagesScanned.toString()

    }

    private fun startSpeechToText() {
        val intent = Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            val prefs = PreferenceManager(requireContext())
            val languageCode = prefs.getLanguage()
            val locale = when (languageCode) {
                "hi" -> "hi-IN"
                "kn" -> "kn-IN"
                "mr" -> "mr-IN"
                "bn" -> "bn-IN"
                "te" -> "te-IN"
                "ta" -> "ta-IN"
                else -> "en-US"
            }
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, locale)
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, locale)
            putExtra(android.speech.RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, locale)
            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Speak the message to scan...")
        }
        try {
            startActivityForResult(intent, SPEECH_REQUEST_CODE)
        } catch (e: Exception) {
            Toast.makeText(requireContext(), "Voice input is not supported on this device", Toast.LENGTH_SHORT).show()
        }
    }

        override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SPEECH_REQUEST_CODE && resultCode == android.app.Activity.RESULT_OK && data != null) {
            val results = data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            if (!results.isNullOrEmpty()) {
                val spokenText = results[0]
                etMessage.setText(spokenText)
                detectScam(spokenText)
            }
        }
    }

    private fun Int.dpToPx(): Int {
        val density = resources.displayMetrics.density
        return (this * density).toInt()
    }

    private fun loadScannedNotifications() {
        if (!isAdded) return
        llScannedNotifications.removeAllViews()
        var scannedList = scamDatabase.getAllScannedNotifications()

        if (scannedList.isEmpty()) {
            val emptyTextView = TextView(requireContext()).apply {
                text = "🛡️ Notification Shield active. Scanned messages will appear here in real-time."
                textSize = 13f
                gravity = android.view.Gravity.CENTER
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                setPadding(16.dpToPx(), 24.dpToPx(), 16.dpToPx(), 24.dpToPx())
            }
            llScannedNotifications.addView(emptyTextView)
            return
        }

        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        for (scan in scannedList.take(6)) {
            val itemLayout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 4.dpToPx(), 0, 4.dpToPx())
                }
                setPadding(4.dpToPx(), 4.dpToPx(), 4.dpToPx(), 4.dpToPx())
            }

            val appIconCard = androidx.cardview.widget.CardView(requireContext()).apply {
                radius = 20.dpToPx().toFloat()
                cardElevation = 0f
                setCardBackgroundColor(Color.parseColor("#F0F4F8"))
                layoutParams = LinearLayout.LayoutParams(40.dpToPx(), 40.dpToPx()).apply {
                    setMargins(0, 0, 12.dpToPx(), 0)
                    gravity = android.view.Gravity.CENTER_VERTICAL
                }
            }
            
            val appLetter = TextView(requireContext()).apply {
                text = when {
                    scan.appName.lowercase().contains("whatsapp") -> "💬"
                    scan.appName.lowercase().contains("myntra") -> "🛍️"
                    scan.appName.lowercase().contains("telegram") -> "👥"
                    scan.appName.lowercase().contains("fida") -> "💰"
                    scan.appName.lowercase().contains("gmail") -> "📧"
                    scan.isScam -> "🚨"
                    else -> "📱"
                }
                textSize = 18f
                gravity = android.view.Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
            appIconCard.addView(appLetter)

            val contentLayout = LinearLayout(requireContext()).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    gravity = android.view.Gravity.CENTER_VERTICAL
                }
            }

            val appTitleText = TextView(requireContext()).apply {
                text = "${scan.appName} • ${timeFormat.format(Date(scan.timestamp))}"
                textSize = 12f
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary))
                setTypeface(null, android.graphics.Typeface.BOLD)
            }

            val messageBodyText = TextView(requireContext()).apply {
                text = if (scan.title.isNotEmpty() && !scan.message.startsWith(scan.title)) "${scan.title}: ${scan.message}" else scan.message
                textSize = 14f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
            }

            contentLayout.addView(appTitleText)
            contentLayout.addView(messageBodyText)

            val badgeCard = androidx.cardview.widget.CardView(requireContext()).apply {
                radius = 10.dpToPx().toFloat()
                cardElevation = 0f
                if (scan.isScam) {
                    setCardBackgroundColor(Color.parseColor("#FFEBEE"))
                } else {
                    setCardBackgroundColor(Color.parseColor("#E8F5E9"))
                }
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    setMargins(8.dpToPx(), 0, 0, 0)
                }
            }

            val badgeText = TextView(requireContext()).apply {
                text = if (scan.isScam) "🚫 Blocked" else "🛡️ Safe"
                textSize = 10f
                setTypeface(null, android.graphics.Typeface.BOLD)
                if (scan.isScam) {
                    setTextColor(Color.parseColor("#C62828"))
                } else {
                    setTextColor(Color.parseColor("#2E7D32"))
                }
                setPadding(8.dpToPx(), 4.dpToPx(), 8.dpToPx(), 4.dpToPx())
            }
            badgeCard.addView(badgeText)

            itemLayout.addView(appIconCard)
            itemLayout.addView(contentLayout)
            itemLayout.addView(badgeCard)

            llScannedNotifications.addView(itemLayout)
            
            val divider = View(requireContext()).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1
                ).apply {
                    setMargins(4.dpToPx(), 4.dpToPx(), 4.dpToPx(), 4.dpToPx())
                }
                setBackgroundColor(Color.parseColor("#E2E8F0"))
            }
            llScannedNotifications.addView(divider)
        }
    }

    override fun onDestroy() {
        voiceHelper?.shutdown()
        super.onDestroy()
    }

    data class DetectionResult(val isScam: Boolean, val confidence: Double, val scamType: String)
}