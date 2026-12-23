package com.gramai.app

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.gramai.app.utils.LanguageManager
import com.gramai.app.utils.LanguageHelper

class LanguageSettingsActivity : AppCompatActivity() {

    private lateinit var spinnerLanguage: Spinner
    private lateinit var btnSave: Button
    private lateinit var tvCurrentLanguage: TextView
    private lateinit var languageManager: LanguageManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_language_settings)

        spinnerLanguage = findViewById(R.id.spinnerLanguage)
        btnSave = findViewById(R.id.btnSave)
        tvCurrentLanguage = findViewById(R.id.tvCurrentLanguage)

        languageManager = LanguageManager(this)

        val languages = arrayOf("English", "हिंदी (Hindi)", "ಕನ್ನಡ (Kannada)", "मराठी (Marathi)", "বাংলা (Bengali)", "తెలుగు (Telugu)", "தமிழ் (Tamil)")
        val languageCodes = arrayOf("en", "hi", "kn", "mr", "bn", "te", "ta")

        val currentLang = languageManager.getCurrentLanguage()
        val currentIndex = languageCodes.indexOf(currentLang).coerceAtLeast(0)

        tvCurrentLanguage.text = "Current Language: ${languages[currentIndex]}"

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, languages)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerLanguage.adapter = adapter
        spinnerLanguage.setSelection(currentIndex)

        btnSave.setOnClickListener {
            val selectedIndex = spinnerLanguage.selectedItemPosition
            val selectedCode = languageCodes[selectedIndex]

            languageManager.setLanguage(selectedCode)
            LanguageHelper.applyLanguage(this, selectedCode)

            Toast.makeText(this, "Language changed! Restarting...", Toast.LENGTH_SHORT).show()

            val intent = Intent(this, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}