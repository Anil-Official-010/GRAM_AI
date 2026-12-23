package com.gramai.app.utils

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.widget.*
import com.gramai.app.R

class LanguageManager(private val context: Context) {

    companion object {
        private const val PREF_NAME = "gramai_prefs"
        private const val KEY_LANGUAGE = "selected_language"
        private const val KEY_FIRST_TIME = "first_time_language"
    }

    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    // Map pincode to recommended language
    private val pincodeLanguageMap = mapOf(
        "56" to "kn", "57" to "kn",  // Karnataka - Kannada
        "40" to "mr", "41" to "mr",  // Maharashtra - Marathi
        "11" to "hi", "12" to "hi", "13" to "hi", "14" to "hi", "15" to "hi",
        "16" to "hi", "17" to "hi", "18" to "hi", "19" to "hi",
        "20" to "hi", "21" to "hi", "22" to "hi", "23" to "hi", "24" to "hi",
        "70" to "bn", "71" to "bn",  // West Bengal - Bengali
        "50" to "te", "51" to "te",  // Telangana - Telugu
        "60" to "ta", "61" to "ta"   // Tamil Nadu - Tamil
    )

    private val languageNames = mapOf(
        "en" to "English",
        "hi" to "हिंदी (Hindi)",
        "kn" to "ಕನ್ನಡ (Kannada)",
        "mr" to "मराठी (Marathi)",
        "bn" to "বাংলা (Bengali)",
        "te" to "తెలుగు (Telugu)",
        "ta" to "தமிழ் (Tamil)"
    )

    fun detectRecommendedLanguage(pincode: String): String {
        if (pincode.length >= 2) {
            val prefix = pincode.substring(0, 2)
            return pincodeLanguageMap[prefix] ?: "en"
        }
        return "en"
    }

    fun getRecommendedLanguageName(pincode: String): String {
        val langCode = detectRecommendedLanguage(pincode)
        return languageNames[langCode] ?: "English"
    }

    fun hasShownLanguageDialog(): Boolean {
        return prefs.getBoolean(KEY_FIRST_TIME, false)
    }

    fun setLanguageDialogShown() {
        prefs.edit().putBoolean(KEY_FIRST_TIME, true).apply()
    }

    fun getCurrentLanguage(): String {
        return prefs.getString(KEY_LANGUAGE, "en") ?: "en"
    }

    fun setLanguage(languageCode: String) {
        prefs.edit().putString(KEY_LANGUAGE, languageCode).apply()
        // Save to PreferenceManager as well
        val prefsManager = PreferenceManager(context)
        prefsManager.setLanguage(languageCode)
    }

    fun isFirstTime(): Boolean {
        return !hasShownLanguageDialog()
    }

    fun showLanguageSelectionDialog(pincode: String, onLanguageSelected: () -> Unit) {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_language_selection, null)
        val tvRecommendation = dialogView.findViewById<TextView>(R.id.tvRecommendation)
        val listLanguages = dialogView.findViewById<ListView>(R.id.listLanguages)
        val btnSkip = dialogView.findViewById<Button>(R.id.btnSkip)

        val recommendedLang = getRecommendedLanguageName(pincode)
        tvRecommendation.text = "Based on your location (Pincode: $pincode), we recommend: $recommendedLang"

        val languages = listOf(
            LanguageOption("English", "en"),
            LanguageOption("हिंदी (Hindi)", "hi"),
            LanguageOption("ಕನ್ನಡ (Kannada)", "kn"),
            LanguageOption("मराठी (Marathi)", "mr"),
            LanguageOption("বাংলা (Bengali)", "bn"),
            LanguageOption("తెలుగు (Telugu)", "te"),
            LanguageOption("தமிழ் (Tamil)", "ta")
        )

        val adapter = ArrayAdapter(context, R.layout.item_language, languages.map { it.name })
        listLanguages.adapter = adapter

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        listLanguages.setOnItemClickListener { _, _, position, _ ->
            val selectedLang = languages[position]
            setLanguage(selectedLang.code)
            setLanguageDialogShown()
            dialog.dismiss()
            onLanguageSelected()
        }

        btnSkip.setOnClickListener {
            setLanguage("en")
            setLanguageDialogShown()
            dialog.dismiss()
            onLanguageSelected()
        }

        dialog.show()
    }
    fun showLanguageDialog(context: Context, pincode: String, onLanguageSelected: () -> Unit) {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_language_selection, null)
        val tvRecommendation = dialogView.findViewById<TextView>(R.id.tvRecommendation)
        val listLanguages = dialogView.findViewById<ListView>(R.id.listLanguages)
        val btnSkip = dialogView.findViewById<Button>(R.id.btnSkip)

        val recommendedLang = getRecommendedLanguageName(pincode)
        tvRecommendation.text = "Based on your location (Pincode: $pincode), we recommend: $recommendedLang"

        val languages = listOf(
            "English", "हिंदी (Hindi)", "ಕನ್ನಡ (Kannada)",
            "मराठी (Marathi)", "বাংলা (Bengali)", "తెలుగు (Telugu)", "தமிழ் (Tamil)"
        )
        val languageCodes = listOf("en", "hi", "kn", "mr", "bn", "te", "ta")

        val adapter = ArrayAdapter(context, R.layout.item_language, languages)
        listLanguages.adapter = adapter

        val dialog = AlertDialog.Builder(context)
            .setView(dialogView)
            .setCancelable(false)
            .create()

        listLanguages.setOnItemClickListener { _, _, position, _ ->
            setLanguage(languageCodes[position])
            setLanguageDialogShown()
            dialog.dismiss()
            onLanguageSelected()
        }

        btnSkip.setOnClickListener {
            setLanguage("en")
            setLanguageDialogShown()
            dialog.dismiss()
            onLanguageSelected()
        }

        dialog.show()
    }

    data class LanguageOption(val name: String, val code: String)
}