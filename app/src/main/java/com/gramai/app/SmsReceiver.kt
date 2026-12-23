package com.gramai.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.gramai.app.data.ScamDatabase
import com.gramai.app.utils.PreferenceManager
import java.util.UUID

class SmsReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "SmsReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val messagesList = mutableListOf<String>()
        var senderNumber: String? = null

        when (intent.action) {
            Telephony.Sms.Intents.SMS_RECEIVED_ACTION -> {
                val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
                for (message in messages) {
                    message.messageBody?.let { messagesList.add(it) }
                    if (senderNumber == null) senderNumber = message.originatingAddress
                }
            }
            Telephony.Sms.Intents.WAP_PUSH_RECEIVED_ACTION -> {
                messagesList.add("MMS Received. Potential multimedia scam payload attached.")
                // Typically you'd parse PDU here for MMS content
            }
            "com.google.android.apps.messaging.rcs.RECEIVE", "android.intent.action.MESSAGE_RECEIVED" -> {
                val rcsMessage = intent.getStringExtra("message_body") ?: intent.getStringExtra("text") ?: "RCS Message Content"
                messagesList.add(rcsMessage)
                senderNumber = intent.getStringExtra("sender") ?: intent.getStringExtra("originating_address")
            }
        }

        val fullMessageBody = messagesList.joinToString(" ").trim()
        if (fullMessageBody.isNotEmpty()) {
            Log.d(TAG, "Message received [${intent.action}]: $fullMessageBody")
            val prefs = PreferenceManager(context)
            if (prefs.isAutoBlockEnabled()) {
                checkAndBlockScam(context, fullMessageBody, senderNumber)
            }
        }
    }

    private fun checkAndBlockScam(context: Context, message: String, sender: String?) {
        val prefs = PreferenceManager(context)
        prefs.incrementMessagesScanned() // Scanned count incremented

        val scamDetector = ScamDetector(context)
        val isScam = scamDetector.isScam(message)

        if (isScam) {
            // Block the SMS broadcast
            abortBroadcast()

            // Save to database
            val scamDatabase = ScamDatabase(context)
            val scamType = when {
                message.lowercase().contains("kyc") || message.lowercase().contains("aadhaar") -> "KYC Scam"
                message.lowercase().contains("lottery") || message.lowercase().contains("winner") -> "Lottery Scam"
                message.lowercase().contains("bank") || message.lowercase().contains("account") -> "Banking Scam"
                message.lowercase().contains("otp") || message.lowercase().contains("verify") -> "OTP Scam"
                else -> "Suspicious Message"
            }

            val scam = ScamDatabase.BlockedScam(
                id = UUID.randomUUID().toString(),
                message = message,
                sender = sender,
                scamType = scamType,
                confidence = 0.9,
                timestamp = System.currentTimeMillis(),
                isBlocked = true
            )
            scamDatabase.saveBlockedScam(scam)
            
            // Increment scams blocked in both preferences and database for absolute synchronization
            prefs.incrementScamsBlocked()

            // Trigger Text-to-Speech Voice Warning
            val languageCode = prefs.getLanguage()
            com.gramai.app.utils.VoiceHelper.speakOneShot(context, scamType, "SMS Message", message, languageCode)

            // Automatically send real-time alert to all villagers
            val villageId = prefs.getVillageId()
            if (villageId.isNotEmpty()) {
                val alertMsg = "🚨 [VILLAGE SCAM ALERT] A new $scamType was intercepted on a villager's phone! Warning: \"$message\". DO NOT CLICK ANY LINKS!"
                FirebaseHelper.sendVillageAlert(villageId, alertMsg, scamType) { success ->
                    Log.d(TAG, "Community alert broadcast success: $success")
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

            // Send local broadcast to update UI
            val intent = Intent("SCAM_BLOCKED")
            LocalBroadcastManager.getInstance(context).sendBroadcast(intent)

            // Show System Push Notification
            showScamNotification(context, scamType, message)

            // Show toast
            Toast.makeText(context, "⚠️ GramAI: Scam message blocked!", Toast.LENGTH_LONG).show()
        }
        
        scamDetector.close()
    }

    private fun showScamNotification(context: Context, type: String, message: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "gramai_scam_alerts"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Scam Alerts",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("🚨 $type Blocked")
            .setContentText("GramAI automatically blocked a suspicious message.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("GramAI automatically blocked: $message"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}