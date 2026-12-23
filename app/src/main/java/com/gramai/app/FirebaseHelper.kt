package com.gramai.app

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Date

object FirebaseHelper {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private const val TAG = "FirebaseHelper"

    // Save scam report to police
    fun saveScamReport(
        villageId: String,
        villageName: String,
        message: String,
        scamType: String,
        confidence: Double,
        onComplete: (Boolean) -> Unit
    ) {
        val report = hashMapOf(
            "villageId" to villageId,
            "villageName" to villageName,
            "message" to message,
            "scamType" to scamType,
            "confidence" to confidence,
            "timestamp" to Date(),
            "status" to "pending",
            "userId" to (auth.currentUser?.uid ?: "anonymous")
        )

        db.collection("policeReports").add(report)
            .addOnSuccessListener {
                Log.d(TAG, "Police report saved")
                onComplete(true)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error: ${e.message}")
                onComplete(false)
            }
    }

    // Send alert to village
    fun sendVillageAlert(
        villageId: String,
        message: String,
        scamType: String,
        onComplete: (Boolean) -> Unit
    ) {
        val alert = hashMapOf(
            "villageId" to villageId,
            "message" to message,
            "scamType" to scamType,
            "timestamp" to Date()
        )

        db.collection("alerts").add(alert)
            .addOnSuccessListener {
                Log.d(TAG, "Alert sent")
                onComplete(true)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error: ${e.message}")
                onComplete(false)
            }
    }
}