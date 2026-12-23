package com.gramai.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.gramai.app.utils.PreferenceManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class VillageGroupActivity : AppCompatActivity() {

    private lateinit var tvLocationInfo: TextView
    private lateinit var tvPincode: TextView
    private lateinit var listVillages: ListView
    private lateinit var tvNoVillages: TextView
    private lateinit var btnCreateVillage: Button
    private lateinit var progressBar: ProgressBar

    private var pincode: String = ""
    private var city: String = ""
    private var district: String = ""
    private var state: String = ""

    data class Village(val name: String, val memberCount: Int, val location: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_village_group)

        tvLocationInfo = findViewById(R.id.tvLocationInfo)
        tvPincode = findViewById(R.id.tvPincode)
        listVillages = findViewById(R.id.listVillages)
        tvNoVillages = findViewById(R.id.tvNoVillages)
        btnCreateVillage = findViewById(R.id.btnCreateVillage)
        progressBar = findViewById(R.id.progressBar)

        pincode = intent.getStringExtra("pincode") ?: ""
        city = intent.getStringExtra("city") ?: ""
        district = intent.getStringExtra("district") ?: ""
        state = intent.getStringExtra("state") ?: ""

        // Display location info
        val locationText = buildString {
            if (city.isNotEmpty()) append("📍 $city, ")
            if (district.isNotEmpty()) append("$district, ")
            if (state.isNotEmpty()) append("$state")
            if (city.isEmpty() && district.isEmpty()) append("📍 Your Area")
        }
        tvLocationInfo.text = locationText
        tvPincode.text = "PIN: $pincode"

        // Get villages specific to this location
        val villages = getVillagesForLocation()

        if (villages.isEmpty()) {
            tvNoVillages.visibility = android.view.View.VISIBLE
            listVillages.visibility = android.view.View.GONE
        } else {
            tvNoVillages.visibility = android.view.View.GONE
            listVillages.visibility = android.view.View.VISIBLE
            val adapter = VillageAdapter(villages)
            listVillages.adapter = adapter

            listVillages.setOnItemClickListener { _, _, position, _ ->
                val selectedVillage = villages[position]
                showJoinDialog(selectedVillage)
            }
        }

        btnCreateVillage.setOnClickListener {
            showCreateVillageDialog()
        }
    }

    private fun getVillagesForLocation(): List<Village> {
        // Based on pincode, return different villages
        return when {
            pincode.startsWith("560") -> listOf(
                Village("Indiranagar", 1800, "East Bangalore"),
                Village("Koramangala", 2200, "South Bangalore"),
                Village("Whitefield", 1500, "East Bangalore"),
                Village("Jayanagar", 1200, "South Bangalore"),
                Village("MG Road", 950, "Central Bangalore")
            )
            pincode.startsWith("110") -> listOf(
                Village("Connaught Place", 1250, "Central Delhi"),
                Village("Karol Bagh", 980, "West Delhi"),
                Village("Lajpat Nagar", 750, "South Delhi"),
                Village("Dwarka", 2100, "West Delhi")
            )
            pincode.startsWith("400") -> listOf(
                Village("Colaba", 1500, "South Mumbai"),
                Village("Bandra", 2100, "West Mumbai"),
                Village("Andheri", 3200, "North Mumbai"),
                Village("Powai", 1800, "Central Mumbai")
            )
            pincode.startsWith("700") -> listOf(
                Village("Park Street", 850, "Central Kolkata"),
                Village("Salt Lake", 1200, "East Kolkata"),
                Village("Howrah", 950, "Howrah"),
                Village("New Town", 800, "North Kolkata")
            )
            pincode.startsWith("600") -> listOf(
                Village("T Nagar", 1100, "Central Chennai"),
                Village("Adyar", 900, "South Chennai"),
                Village("Anna Nagar", 1300, "West Chennai")
            )
            pincode.startsWith("500") -> listOf(
                Village("Hitech City", 2000, "West Hyderabad"),
                Village("Banjara Hills", 1700, "Central Hyderabad"),
                Village("Secunderabad", 800, "North Hyderabad")
            )
            else -> listOf(
                Village("${city} Main Village", 350, city.ifEmpty { "Your Area" }),
                Village("${city} New Colony", 180, city.ifEmpty { "Your Area" }),
                Village("${city} Rural", 95, city.ifEmpty { "Your Area" })
            )
        }
    }

    private fun showJoinDialog(village: Village) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Join Village")
            .setMessage("Do you want to join ${village.name}?\n\n📍 ${village.location}\n👥 ${village.memberCount} members")
            .setPositiveButton("Join") { _, _ ->
                joinVillage(village)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun joinVillage(village: Village) {
        progressBar.visibility = ProgressBar.VISIBLE
        btnCreateVillage.isEnabled = false

        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            progressBar.visibility = ProgressBar.GONE
            btnCreateVillage.isEnabled = true

            // Save village info - Using pincode to group ALL users in the same area
            val prefs = PreferenceManager(this)
            val deterministicId = "pincode_$pincode"
            prefs.setVillageId(deterministicId)
            prefs.setVillageName(village.name)
            prefs.setPincode(pincode)

            Toast.makeText(this, "✅ Joined ${village.name} successfully!", Toast.LENGTH_LONG).show()

            val intent = Intent(this, DashboardActivity::class.java)
            intent.putExtra("villageName", village.name)
            startActivity(intent)
            finish()
        }, 1500)
    }

    private fun showCreateVillageDialog() {
        val input = EditText(this)
        input.hint = "Enter village name"
        input.setText(city.ifEmpty { "New Village" })

        MaterialAlertDialogBuilder(this)
            .setTitle("Create New Village")
            .setMessage("Create a new village group for:\n📍 ${city.ifEmpty { "Your Area" }}\n📮 PIN: $pincode")
            .setView(input)
            .setPositiveButton("Create") { _, _ ->
                val villageName = input.text.toString().trim()
                if (villageName.isNotEmpty()) {
                    createVillage(villageName)
                } else {
                    Toast.makeText(this, "Please enter village name", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun createVillage(villageName: String) {
        progressBar.visibility = ProgressBar.VISIBLE
        btnCreateVillage.isEnabled = false

        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            progressBar.visibility = ProgressBar.GONE
            btnCreateVillage.isEnabled = true

            val prefs = PreferenceManager(this)
            // Using pincode to group ALL users in the same area together regardless of custom name
            val deterministicId = "pincode_$pincode"
            prefs.setVillageId(deterministicId)
            prefs.setVillageName(villageName)
            prefs.setPincode(pincode)

            Toast.makeText(this, "✅ Village '$villageName' created! You are the admin.", Toast.LENGTH_LONG).show()

            val intent = Intent(this, DashboardActivity::class.java)
            intent.putExtra("villageName", villageName)
            startActivity(intent)
            finish()
        }, 1500)
    }

    inner class VillageAdapter(private val villages: List<Village>) : ArrayAdapter<Village>(this@VillageGroupActivity, 0, villages) {
        override fun getView(position: Int, convertView: android.view.View?, parent: android.view.ViewGroup): android.view.View {
            val view = convertView ?: layoutInflater.inflate(android.R.layout.simple_list_item_2, parent, false)
            val village = getItem(position)

            val text1 = view.findViewById<TextView>(android.R.id.text1)
            val text2 = view.findViewById<TextView>(android.R.id.text2)

            text1.text = village?.name
            text1.setTextColor(resources.getColor(R.color.text_primary))
            text2.text = "${village?.location} • ${village?.memberCount} members"
            text2.setTextColor(resources.getColor(R.color.text_secondary))

            return view
        }
    }
}