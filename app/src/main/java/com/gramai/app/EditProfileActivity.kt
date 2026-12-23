package com.gramai.app

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.gramai.app.utils.PreferenceManager

class EditProfileActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etPhone: EditText
    private lateinit var etVillage: EditText
    private lateinit var etPincode: EditText
    private lateinit var etPlace: EditText
    private lateinit var btnSave: Button
    private lateinit var btnCancel: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        etName = findViewById(R.id.etName)
        etPhone = findViewById(R.id.etPhone)
        etVillage = findViewById(R.id.etVillage)
        etPincode = findViewById(R.id.etPincode)
        etPlace = findViewById(R.id.etPlace)
        btnSave = findViewById(R.id.btnSave)
        btnCancel = findViewById(R.id.btnCancel)

        val prefs = PreferenceManager(this)

        // Load existing data
        etName.setText(prefs.getUserName())
        etPhone.setText(prefs.getMobile())
        etVillage.setText(prefs.getVillageName())
        etPincode.setText(prefs.getPincode())
        etPlace.setText(prefs.getPlace())

        btnSave.setOnClickListener {
            val name = etName.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val village = etVillage.text.toString().trim()
            val pincode = etPincode.text.toString().trim()
            val place = etPlace.text.toString().trim()

            prefs.setUserName(name)
            prefs.setMobile(phone)
            prefs.setVillageName(village)
            prefs.setPincode(pincode)
            prefs.setPlace(place)

            Toast.makeText(this, "Profile Updated!", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
        }

        btnCancel.setOnClickListener {
            finish()
        }
    }
}