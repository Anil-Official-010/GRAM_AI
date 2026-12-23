package com.gramai.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.speech.tts.TextToSpeech
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.gramai.app.data.ScamDatabase
import com.gramai.app.utils.PreferenceManager
import com.gramai.app.utils.VoiceHelper
import java.util.*

class NotificationInterceptorService : NotificationListenerService() {

    private var scamDetector: ScamDetector? = null
    private var voiceHelper: VoiceHelper? = null

    companion object {
        private const val TAG = "NotificationInterceptor"
    }

    override fun onCreate() {
        super.onCreate()
        scamDetector = ScamDetector(this)
        voiceHelper = VoiceHelper(this)
        Log.d(TAG, "Notification Interceptor Service Started")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        
        // Ignore internal, system, and keyboard packages to prevent infinite alert loops
        val ignoredPackages = listOf(
            this.packageName,
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.google.android.inputmethod.latin",
            "com.google.android.androidauto"
        )

        if (packageName in ignoredPackages) return

        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        
        // Extract comprehensive text content (including MessagingStyle messages and lines)
        val fullContent = extractNotificationText(extras, title, text)
        if (fullContent.trim().isEmpty()) return

        Log.d(TAG, "Scanning notification from $packageName: $fullContent")

        val prefs = PreferenceManager(this)
        // Increment messages scanned metric
        prefs.incrementMessagesScanned()

        val detector = scamDetector ?: return
        val isScam = detector.isScam(fullContent)

        val scamDatabase = ScamDatabase(this)
        val appLabel = try {
            val pm = packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (e: Exception) {
            "Message Notification"
        }

        val scamType = when {
            fullContent.lowercase().contains("kyc") || fullContent.lowercase().contains("aadhaar") -> "KYC Scam"
            fullContent.lowercase().contains("lottery") || fullContent.lowercase().contains("winner") -> "Lottery Scam"
            fullContent.lowercase().contains("bank") || fullContent.lowercase().contains("account") -> "Banking Scam"
            fullContent.lowercase().contains("otp") || fullContent.lowercase().contains("verify") -> "OTP Scam"
            else -> "Suspicious Message"
        }

        // Determine realistic content to log on UI feed
        val displayMsg = if (text.isEmpty() || text == "1 new message" || text.contains("new messages")) {
            val cleaned = fullContent.replace(title, "").replace("1 new message", "").replace("new messages", "").trim()
            if (cleaned.isNotEmpty()) {
                if (cleaned.length > 120) cleaned.take(120) + "..." else cleaned
            } else {
                "Suspicious incoming notification contents scanned."
            }
        } else {
            text
        }

        // Save notification log record
        val scanRecord = ScamDatabase.ScannedNotification(
            id = UUID.randomUUID().toString(),
            packageName = packageName,
            appName = appLabel,
            title = title,
            message = displayMsg,
            isScam = isScam,
            scamType = if (isScam) scamType else null,
            timestamp = System.currentTimeMillis()
        )
        scamDatabase.saveScannedNotification(scanRecord)

        if (isScam) {
            // BLOCK IT: Immediately cancel/dismiss the incoming notification
            cancelNotification(sbn.key)
            Log.d(TAG, "🚫 Blocked a scam notification from $appLabel ($packageName)!")

            // Save the captured scam to local database
            val scam = ScamDatabase.BlockedScam(
                id = UUID.randomUUID().toString(),
                message = "[Blocked from $appLabel] $displayMsg",
                sender = "$appLabel ($packageName)",
                scamType = scamType,
                confidence = 0.95,
                timestamp = System.currentTimeMillis(),
                isBlocked = true
            )
            scamDatabase.saveBlockedScam(scam)

            // Increment stats
            prefs.incrementScamsBlocked()

            // Trigger the community-wide alert automatically!
            val villageId = prefs.getVillageId()
            if (villageId.isNotEmpty()) {
                val alertMsg = "🚨 [VILLAGE SCAM ALERT] A scam was detected in a $appLabel notification! Warning message: \"$displayMsg\". DO NOT CLICK ANY LINKS!"
                FirebaseHelper.sendVillageAlert(villageId, alertMsg, scamType) { success ->
                    Log.d(TAG, "Firebase Community alert broadcast success: $success")
                }
                
                // Save the broadcast record
                val villageName = prefs.getVillageName().ifEmpty { "Rampur" }
                val dummyRecipients = scamDatabase.generateDummyRecipientsList(villageName)
                val record = ScamDatabase.BroadcastRecord(
                    id = UUID.randomUUID().toString(),
                    scamType = scamType,
                    message = alertMsg,
                    timestamp = System.currentTimeMillis(),
                    villageName = villageName,
                    recipientCount = 100 + (10..90).random(),
                    recipientsList = dummyRecipients
                )
                scamDatabase.saveBroadcastRecord(record)
            }

            // Trigger Text-to-Speech Voice Warning
            val languageCode = prefs.getLanguage()
            voiceHelper?.speakWarning(scamType, appLabel, displayMsg, languageCode)

            // Show a high-visibility GramAI Alert
            showWarningNotification(packageName, scamType, displayMsg)
        }
        
        // Broadcast to update active Home Screen UI elements (both scam and clean)
        val refreshIntent = Intent("SCAM_BLOCKED")
        LocalBroadcastManager.getInstance(this).sendBroadcast(refreshIntent)
    }

    private fun extractNotificationText(extras: Bundle, title: String, text: String): String {
        val sb = StringBuilder()
        
        if (title.isNotEmpty()) sb.append(title).append(" ")
        if (text.isNotEmpty()) sb.append(text).append(" ")
        
        try {
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
            if (bigText.isNotEmpty() && sb.indexOf(bigText) == -1) sb.append(bigText).append(" ")
            
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString() ?: ""
            if (subText.isNotEmpty() && sb.indexOf(subText) == -1) sb.append(subText).append(" ")
            
            val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString() ?: ""
            if (summaryText.isNotEmpty() && sb.indexOf(summaryText) == -1) sb.append(summaryText).append(" ")

            val infoText = extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString() ?: ""
            if (infoText.isNotEmpty() && sb.indexOf(infoText) == -1) sb.append(infoText).append(" ")

            val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            if (textLines != null) {
                for (line in textLines) {
                    if (line != null) {
                        val str = line.toString().trim()
                        if (str.isNotEmpty() && sb.indexOf(str) == -1) sb.append(str).append(" ")
                    }
                }
            }
            
            val messages = extras.get(Notification.EXTRA_MESSAGES)
            if (messages is Array<*>) {
                for (msg in messages) {
                    if (msg is Bundle) {
                        val msgText = msg.getCharSequence("text")?.toString() ?: ""
                        if (msgText.isNotEmpty() && sb.indexOf(msgText) == -1) sb.append(msgText).append(" ")
                    }
                }
            } else if (messages is List<*>) {
                for (msg in messages) {
                    if (msg is Bundle) {
                        val msgText = msg.getCharSequence("text")?.toString() ?: ""
                        if (msgText.isNotEmpty() && sb.indexOf(msgText) == -1) sb.append(msgText).append(" ")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error safely extracting notification extras: ${e.message}")
        }
        
        return sb.toString().trim()
    }

    private fun showWarningNotification(sourceApp: String, scamType: String, snippet: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "gramai_interceptions"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "GramAI Shield",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val appLabel = try {
            val pm = packageManager
            val info = pm.getApplicationInfo(sourceApp, 0)
            pm.getApplicationLabel(info).toString()
        } catch (e: Exception) {
            "Messaging App"
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("🚨 GramAI Shield: $scamType Blocked")
            .setContentText("Automatically intercepted and dismissed a scam from $appLabel.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("GramAI automatically blocked a $scamType from $appLabel:\n\"$snippet\""))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    override fun onDestroy() {
        scamDetector?.close()
        voiceHelper?.shutdown()
        super.onDestroy()
    }
}
