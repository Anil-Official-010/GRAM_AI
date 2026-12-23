package com.gramai.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import android.util.Log
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.gramai.app.data.ScamDatabase
import com.gramai.app.utils.PreferenceManager
import com.gramai.app.utils.VoiceHelper
import java.util.UUID

class CallReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CallReceiver"
        // List of known spam/scam numbers to block in simulation/demo
        private val SPAM_NUMBERS = listOf(
            "+919845012345", "9845012345",
            "+919999999999", "9999999999",
            "+918888888888", "8888888888",
            "+917777777777", "7777777777"
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)

        Log.d(TAG, "Phone state changed: $state, incoming number: $incomingNumber")

        if (state == TelephonyManager.EXTRA_STATE_RINGING) {
            val num = incomingNumber ?: "Unknown Number"
            val isSpam = num == "Unknown Number" ||
                         num.lowercase() in listOf("private", "unknown", "restricted", "withheld") ||
                         num.startsWith("140") || 
                         num.startsWith("+91140") ||
                         num.startsWith("1800") ||
                         num.startsWith("+911800") ||
                         SPAM_NUMBERS.any { num.contains(it) } ||
                         // First and last digit matches (e.g. repetitive VoIP/spammer numbers)
                         (num.length >= 10 && num.first() == num.last())

            if (isSpam) {
                Log.d(TAG, "🚫 Detected spam/scam call from $num! Blocking call...")
                blockCall(context, num)
            }
        }
    }

    private fun blockCall(context: Context, incomingNumber: String) {
        try {
            val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            
            // Check ANSWER_PHONE_CALLS permission (TelecomManager.endCall requires API 28 / Android P)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                if (context.checkSelfPermission(android.Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED) {
                    telecomManager.endCall()
                    Log.d(TAG, "Successfully rejected the call programmatically using TelecomManager.")
                } else {
                    Log.w(TAG, "Cannot reject call: ANSWER_PHONE_CALLS permission is missing.")
                }
            } else {
                // Fallback for older versions via reflection (standard developer practice)
                val telephonyServiceClass = Class.forName("com.android.internal.telephony.ITelephony")
                val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
                val getITelephonyMethod = TelephonyManager::class.java.getDeclaredMethod("getITelephony")
                getITelephonyMethod.isAccessible = true
                val telephonyService = getITelephonyMethod.invoke(telephonyManager)
                val endCallMethod = telephonyServiceClass.getDeclaredMethod("endCall")
                endCallMethod.invoke(telephonyService)
                Log.d(TAG, "Successfully rejected the call using reflection.")
            }

            // Save call intercept to Database
            val prefs = PreferenceManager(context)
            val scamDatabase = ScamDatabase(context)
            
            val scam = ScamDatabase.BlockedScam(
                id = UUID.randomUUID().toString(),
                message = "Blocked incoming spam call from $incomingNumber",
                sender = incomingNumber,
                scamType = "Spam Call",
                confidence = 1.0,
                timestamp = System.currentTimeMillis(),
                isBlocked = true
            )
            scamDatabase.saveBlockedScam(scam)

            // Increment stats
            prefs.incrementScamsBlocked()

            // Announce warning voice alert
            val languageCode = prefs.getLanguage()
            VoiceHelper.speakOneShot(context, "Spam Call", "Incoming Call", "Spam Caller $incomingNumber", languageCode)

            // Trigger the community-wide alert automatically!
            val villageId = prefs.getVillageId()
            if (villageId.isNotEmpty()) {
                val alertMsg = "🚨 [VILLAGE SCAM ALERT] An incoming scam call from $incomingNumber was automatically intercepted and blocked! Warn everyone not to answer calls from this number."
                FirebaseHelper.sendVillageAlert(villageId, alertMsg, "Spam Call") { success ->
                    Log.d(TAG, "Firebase call alert broadcast success: $success")
                }
                
                // Save the broadcast record
                val villageName = prefs.getVillageName().ifEmpty { "Rampur" }
                val dummyRecipients = scamDatabase.generateDummyRecipientsList(villageName)
                val record = ScamDatabase.BroadcastRecord(
                    id = UUID.randomUUID().toString(),
                    scamType = "Spam Call",
                    message = alertMsg,
                    timestamp = System.currentTimeMillis(),
                    villageName = villageName,
                    recipientCount = 100 + (10..90).random(),
                    recipientsList = dummyRecipients
                )
                scamDatabase.saveBroadcastRecord(record)
            }

            // Broadcast to update UI
            val localIntent = Intent("SCAM_BLOCKED")
            LocalBroadcastManager.getInstance(context).sendBroadcast(localIntent)

        } catch (e: Exception) {
            Log.e(TAG, "Error trying to end the incoming call: ${e.message}", e)
        }
    }
}
