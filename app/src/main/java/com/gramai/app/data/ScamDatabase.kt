package com.gramai.app.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date

class ScamDatabase(private val context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("scam_db", Context.MODE_PRIVATE)
    private val gson = Gson()

    data class BlockedScam(
        val id: String,
        val message: String,
        val sender: String?,
        val scamType: String,
        val confidence: Double,
        val timestamp: Long = System.currentTimeMillis(),
        val isBlocked: Boolean = true
    )

    data class BroadcastRecord(
        val id: String,
        val scamType: String,
        val message: String,
        val timestamp: Long,
        val villageName: String,
        val recipientCount: Int,
        val recipientsList: String
    )

    data class ScannedNotification(
        val id: String,
        val packageName: String,
        val appName: String,
        val title: String,
        val message: String,
        val isScam: Boolean,
        val scamType: String?,
        val timestamp: Long = System.currentTimeMillis()
    )

    fun saveBroadcastRecord(record: BroadcastRecord) {
        val records = getAllBroadcastRecords().toMutableList()
        records.add(0, record)
        if (records.size > 100) {
            records.removeAt(records.size - 1)
        }
        val json = gson.toJson(records)
        prefs.edit().putString("broadcast_records", json).apply()
    }

    fun getAllBroadcastRecords(): List<BroadcastRecord> {
        val json = prefs.getString("broadcast_records", "[]")
        val type = object : TypeToken<List<BroadcastRecord>>() {}.type
        return gson.fromJson(json, type)
    }

    fun saveScannedNotification(notification: ScannedNotification) {
        val list = getAllScannedNotifications().toMutableList()
        list.add(0, notification)
        if (list.size > 50) {
            list.removeAt(list.size - 1)
        }
        val json = gson.toJson(list)
        prefs.edit().putString("scanned_notifications", json).apply()
    }

    fun getAllScannedNotifications(): List<ScannedNotification> {
        val json = prefs.getString("scanned_notifications", "[]")
        val type = object : TypeToken<List<ScannedNotification>>() {}.type
        val list: List<ScannedNotification> = gson.fromJson(json, type) ?: emptyList()
        
        // Filter out items older than 24 hours
        val cutoff = System.currentTimeMillis() - (24 * 60 * 60 * 1000)
        val filteredList = list.filter { it.timestamp > cutoff }
        
        // Auto-delete: Save the cleaned list back to storage if items were removed
        if (filteredList.size != list.size) {
            prefs.edit().putString("scanned_notifications", gson.toJson(filteredList)).apply()
        }
        
        return filteredList
    }

    fun saveBlockedScam(scam: BlockedScam) {
        val scams = getAllBlockedScams().toMutableList()
        scams.add(0, scam)

        // Keep only last 100 scams
        if (scams.size > 100) {
            scams.removeAt(scams.size - 1)
        }

        val json = gson.toJson(scams)
        prefs.edit().putString("blocked_scams", json).apply()
        updateScamCounters(scam)
    }

    fun getAllBlockedScams(): List<BlockedScam> {
        val json = prefs.getString("blocked_scams", "[]")
        val type = object : TypeToken<List<BlockedScam>>() {}.type
        return gson.fromJson(json, type)
    }

    fun getRecentScams(limit: Int = 10): List<BlockedScam> {
        return getAllBlockedScams().take(limit)
    }

    private fun updateScamCounters(scam: BlockedScam) {
        // Update scam type counters
        val key = "count_${scam.scamType.lowercase().replace(" ", "_")}"
        val current = prefs.getInt(key, 0)
        prefs.edit().putInt(key, current + 1).apply()

        // Update total count
        val total = prefs.getInt("total_scams", 0)
        prefs.edit().putInt("total_scams", total + 1).apply()
    }

    fun getScamCountByType(scamType: String): Int {
        val key = "count_${scamType.lowercase().replace(" ", "_")}"
        return prefs.getInt(key, 0)
    }

    fun getTotalScamsBlocked(): Int {
        return prefs.getInt("total_scams", 0)
    }

    fun getScamTypeCounts(): Map<String, Int> {
        val types = listOf("KYC Scam", "Lottery Scam", "Banking Scam", "Suspicious Message", "OTP Scam", "Job Scam", "Spam Call", "Blackmail/Harassment")
        val counts = mutableMapOf<String, Int>()
        for (type in types) {
            counts[type] = getScamCountByType(type)
        }
        return counts
    }

    fun generateDummyRecipientsList(villageName: String): String {
        val firstNames = listOf(
            "Ramesh", "Suresh", "Amit", "Rajesh", "Priya", "Sunita", "Meena", "Kiran",
            "Vijay", "Anil", "Sanjay", "Jyoti", "Gopal", "Radha", "Vikram", "Latha",
            "Mahesh", "Savitha", "Naveen", "Divya", "Rahul", "Pooja", "Arun", "Deepa",
            "Mohan", "Seema", "Raju", "Kavitha", "Hari", "Uma"
        )
        val lastInitials = listOf("K.", "D.", "S.", "M.", "R.", "L.", "P.", "T.", "G.", "V.", "N.", "C.", "A.", "B.", "J.")
        val random = java.util.Random(villageName.hashCode().toLong() + System.currentTimeMillis())
        val names = mutableListOf<String>()
        for (i in 0..12) {
            val fn = firstNames[random.nextInt(firstNames.size)]
            val ln = lastInitials[random.nextInt(lastInitials.size)]
            val phone = "9845${random.nextInt(900000) + 100000}"
            names.add("$fn $ln ($phone)")
        }
        return names.joinToString(", ")
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }
}