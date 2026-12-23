package com.gramai.app.utils

import android.content.Context
import android.content.SharedPreferences

class PreferenceManager(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("gramai_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_MOBILE = "mobile"
        private const val KEY_VILLAGE_ID = "village_id"
        private const val KEY_VILLAGE_NAME = "village_name"
        private const val KEY_PINCODE = "pincode"
        private const val KEY_PLACE = "place"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_AUTO_BLOCK = "auto_block"
        private const val KEY_NOTIFICATIONS = "notifications"
        private const val KEY_SCAMS_BLOCKED = "scams_blocked"
        private const val KEY_MESSAGES_SCANNED = "messages_scanned"
        private const val KEY_FCM_TOKEN = "fcm_token"
        private const val KEY_LOGGED_IN = "logged_in"
    }

    // ==================== USER INFO ====================

    fun saveUser(userId: String, mobile: String, villageId: String, villageName: String, pincode: String) {
        prefs.edit().apply {
            putString(KEY_USER_ID, userId)
            putString(KEY_MOBILE, mobile)
            putString(KEY_VILLAGE_ID, villageId)
            putString(KEY_VILLAGE_NAME, villageName)
            putString(KEY_PINCODE, pincode)
            putBoolean(KEY_LOGGED_IN, true)
            apply()
        }
    }
    fun setLoggedIn(loggedIn: Boolean) {
        prefs.edit().putBoolean("logged_in", loggedIn).apply()
    }
    fun getUserId(): String = prefs.getString(KEY_USER_ID, "") ?: ""

    fun getMobile(): String = prefs.getString(KEY_MOBILE, "") ?: ""

    fun setMobile(mobile: String) {
        prefs.edit().putString(KEY_MOBILE, mobile).apply()
    }

    fun getVillageId(): String = prefs.getString(KEY_VILLAGE_ID, "") ?: ""

    fun setVillageId(id: String) {
        prefs.edit().putString(KEY_VILLAGE_ID, id).apply()
    }

    fun getVillageName(): String = prefs.getString(KEY_VILLAGE_NAME, "") ?: ""

    fun setVillageName(name: String) {
        prefs.edit().putString(KEY_VILLAGE_NAME, name).apply()
    }

    fun getPincode(): String = prefs.getString(KEY_PINCODE, "") ?: ""

    fun setPincode(pincode: String) {
        prefs.edit().putString(KEY_PINCODE, pincode).apply()
    }

    fun getUserName(): String = prefs.getString(KEY_USER_NAME, "") ?: ""

    fun setUserName(name: String) {
        prefs.edit().putString(KEY_USER_NAME, name).apply()
    }

    fun getPlace(): String = prefs.getString(KEY_PLACE, "") ?: ""

    fun setPlace(place: String) {
        prefs.edit().putString(KEY_PLACE, place).apply()
    }

    fun isLoggedIn(): Boolean = prefs.getBoolean(KEY_LOGGED_IN, false)

    // ==================== LANGUAGE ====================

    fun setLanguage(language: String) {
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
    }

    fun getLanguage(): String = prefs.getString(KEY_LANGUAGE, "en") ?: "en"

    // ==================== SETTINGS ====================

    fun setAutoBlockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BLOCK, enabled).apply()
    }

    fun isAutoBlockEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_BLOCK, true)

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply()
    }

    fun areNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_NOTIFICATIONS, true)

    // ==================== STATISTICS ====================

    fun incrementScamsBlocked() {
        val current = prefs.getInt(KEY_SCAMS_BLOCKED, 0)
        prefs.edit().putInt(KEY_SCAMS_BLOCKED, current + 1).apply()
    }

    fun getScamsBlocked(): Int = prefs.getInt(KEY_SCAMS_BLOCKED, 0)

    fun setScamsBlocked(count: Int) {
        prefs.edit().putInt(KEY_SCAMS_BLOCKED, count).apply()
    }

    fun incrementMessagesScanned() {
        val current = prefs.getInt(KEY_MESSAGES_SCANNED, 0)
        prefs.edit().putInt(KEY_MESSAGES_SCANNED, current + 1).apply()
    }

    fun getMessagesScanned(): Int = prefs.getInt(KEY_MESSAGES_SCANNED, 0)

    fun setMessagesScanned(count: Int) {
        prefs.edit().putInt(KEY_MESSAGES_SCANNED, count).apply()
    }

    // ==================== FCM TOKEN ====================

    fun saveFCMToken(token: String) {
        prefs.edit().putString(KEY_FCM_TOKEN, token).apply()
    }

    fun getFCMToken(): String = prefs.getString(KEY_FCM_TOKEN, "") ?: ""

    // ==================== CLEAR ====================

    fun clear() {
        prefs.edit().clear().apply()
    }
    // Police Station Methods
    fun setPoliceStationName(name: String) {
        prefs.edit().putString("police_name", name).apply()
    }

    fun getPoliceStationName(): String = prefs.getString("police_name", "") ?: ""

    fun setPoliceStationAddress(address: String) {
        prefs.edit().putString("police_address", address).apply()
    }

    fun getPoliceStationAddress(): String = prefs.getString("police_address", "") ?: ""

    fun setPoliceStationPhone(phone: String) {
        prefs.edit().putString("police_phone", phone).apply()
    }

    fun getPoliceStationPhone(): String = prefs.getString("police_phone", "") ?: ""

    fun setPoliceStationEmail(email: String) {
        prefs.edit().putString("police_email", email).apply()
    }


    fun getPoliceStationEmail(): String = prefs.getString("police_email", "") ?: ""

    fun setPoliceStationJurisdiction(jurisdiction: String) {
        prefs.edit().putString("police_jurisdiction", jurisdiction).apply()
    }

    fun getPoliceStationJurisdiction(): String = prefs.getString("police_jurisdiction", "") ?: ""
}