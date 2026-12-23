package com.gramai.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.io.IOException
import java.util.Locale
import com.gramai.app.utils.LanguageManager
import com.gramai.app.utils.PreferenceManager


class LocationActivity : AppCompatActivity() {

    private lateinit var btnEnableLocation: Button
    private lateinit var btnManual: Button
    private lateinit var btnContinue: Button
    private lateinit var etPincode: EditText
    private lateinit var locationProgress: ProgressBar
    private lateinit var tvLocationResult: TextView

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var currentPincode: String = ""

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_location)

        btnEnableLocation = findViewById(R.id.btnEnableLocation)
        btnManual = findViewById(R.id.btnManual)
        btnContinue = findViewById(R.id.btnContinue)
        etPincode = findViewById(R.id.etPincode)
        locationProgress = findViewById(R.id.locationProgress)
        tvLocationResult = findViewById(R.id.tvLocationResult)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        btnEnableLocation.setOnClickListener {
            checkLocationPermission()
        }

        btnManual.setOnClickListener {
            if (etPincode.visibility == android.view.View.GONE) {
                etPincode.visibility = android.view.View.VISIBLE
                btnContinue.visibility = android.view.View.VISIBLE
                btnManual.text = "Cancel"
            } else {
                etPincode.visibility = android.view.View.GONE
                btnContinue.visibility = android.view.View.GONE
                etPincode.text.clear()
                btnManual.text = getString(R.string.manual_pincode)
            }
        }

        btnContinue.setOnClickListener {
            val pincode = etPincode.text.toString().trim()
            if (pincode.length == 6) {
                currentPincode = pincode
                val resolvedCity = resolveCityFromPincode(pincode)
                
                val prefs = PreferenceManager(this)
                prefs.setPincode(pincode)
                prefs.setVillageName(resolvedCity)

                val languageManager = LanguageManager(this)
                if (languageManager.isFirstTime()) {
                    languageManager.showLanguageSelectionDialog(pincode) {
                        goToVillageGroup()
                    }
                } else {
                    goToVillageGroup()
                }
            } else {
                Toast.makeText(this, "Please enter valid 6-digit pincode", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun resolveCityFromPincode(pincode: String): String {
        return when {
            pincode.startsWith("560") -> "Bengaluru"
            pincode.startsWith("110") -> "Delhi"
            pincode.startsWith("400") -> "Mumbai"
            pincode.startsWith("700") -> "Kolkata"
            pincode.startsWith("600") -> "Chennai"
            pincode.startsWith("500") -> "Hyderabad"
            else -> "Your Area"
        }
    }

    private fun checkLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED -> {
                getCurrentLocation()
            }
            ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION) -> {
                Toast.makeText(this, "Location permission is needed to find your village", Toast.LENGTH_LONG).show()
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
            }
            else -> {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            LOCATION_PERMISSION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    getCurrentLocation()
                } else {
                    Toast.makeText(this, "Location permission denied. You can enter pincode manually.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun getCurrentLocation() {
        locationProgress.visibility = ProgressBar.VISIBLE
        tvLocationResult.text = getString(R.string.detecting_location)

        val cancellationTokenSource = CancellationTokenSource()
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    getPincodeFromLocation(location)
                } else {
                    locationProgress.visibility = ProgressBar.GONE
                    tvLocationResult.text = "Could not detect location. Please enter pincode manually."
                }
            }
    }
    private fun getPincodeFromLocation(location: Location) {
        val geocoder = Geocoder(this, Locale.getDefault())
        try {
            val addresses: List<Address> = geocoder.getFromLocation(location.latitude, location.longitude, 1) ?: emptyList()
            if (addresses.isNotEmpty()) {
                val pincode = addresses[0].postalCode
                if (!pincode.isNullOrEmpty()) {
                    currentPincode = pincode
                    val address = addresses[0]
                    
                    var villageName = address.subLocality
                    
                    // If subLocality is null, try featureName if it's not a number (like a street or area name)
                    if (villageName.isNullOrEmpty() && !address.featureName.isNullOrEmpty() && address.featureName.toIntOrNull() == null) {
                        villageName = address.featureName
                    }
                    
                    // Fallback to locality (city) if everything else fails
                    if (villageName.isNullOrEmpty()) {
                        villageName = address.locality ?: "Your Village"
                    }

                    tvLocationResult.text = "📍 $villageName\nPIN: $pincode"
                    locationProgress.visibility = ProgressBar.GONE
                    
                    // Save village name to preferences
                    val prefs = PreferenceManager(this)
                    prefs.setPincode(pincode)
                    prefs.setVillageName(villageName ?: "Your Village")

                    // Show language selection dialog (if not shown before)
                    val languageManager = LanguageManager(this)
                    if (languageManager.isFirstTime()) {
                        languageManager.showLanguageSelectionDialog(pincode) {
                            goToVillageGroup()
                        }
                    } else {
                        goToVillageGroup()
                    }
                    return
                }
            }
            locationProgress.visibility = ProgressBar.GONE
            tvLocationResult.text = "Could not find pincode. Please enter manually."
        } catch (e: IOException) {
            locationProgress.visibility = ProgressBar.GONE
            tvLocationResult.text = "Error detecting location. Please enter manually."
            e.printStackTrace()
        }
    }


    private fun detectLanguageFromLocation(pincode: String): String {
        // Map pincode ranges to languages
        return when {
            pincode.startsWith("11") -> "hi"  // Delhi - Hindi
            pincode.startsWith("40") -> "mr"  // Mumbai - Marathi
            pincode.startsWith("70") -> "bn"  // Kolkata - Bengali
            pincode.startsWith("50") -> "te"  // Hyderabad - Telugu
            pincode.startsWith("60") -> "ta"  // Chennai - Tamil
            else -> "hi"  // Default Hindi
        }
    }

    private fun saveLanguagePreference(pincode: String) {
        val language = detectLanguageFromLocation(pincode)
        PreferenceManager(this).setLanguage(language)
    }

    private fun goToVillageGroup() {
        val intent = Intent(this, VillageGroupActivity::class.java)
        intent.putExtra("pincode", currentPincode)
        startActivity(intent)
    }
}