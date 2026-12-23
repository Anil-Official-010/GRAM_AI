package com.gramai.app

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.gramai.app.model.PoliceStation
import com.gramai.app.utils.PreferenceManager
import java.text.SimpleDateFormat
import java.util.*

class PoliceReportActivity : AppCompatActivity() {

    private lateinit var tvReportContent: TextView
    private lateinit var btnGenerate: Button
    private lateinit var btnShare: Button
    private lateinit var btnEditStation: Button
    private lateinit var progressBar: ProgressBar
    private lateinit var btnDate: Button
    private lateinit var btnTime: Button

    private var selectedDate: String = ""
    private var selectedTime: String = ""
    private var scamType: String = "Suspicious Message"
    private var confidence: Double = 0.92
    private var scamMessage: String = "Test Scam Message"

    private var policeStation: PoliceStation = PoliceStation(
        name = "Local Police Station",
        address = "Near Bus Stand, Main Road",
        phone = "100",
        email = "police@gramai.com",
        jurisdiction = "Your Area"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_police_report)

        // Get data from intent
        scamMessage = intent.getStringExtra("scamMessage") ?: ""
        scamType = intent.getStringExtra("scamType") ?: ""
        confidence = intent.getDoubleExtra("confidence", -1.0)

        // Auto-load most recent blocked scam from database if no extras are passed!
        if (scamMessage.isEmpty() || confidence < 0) {
            val scamDb = com.gramai.app.data.ScamDatabase(this)
            val recentScams = scamDb.getRecentScams(1)
            if (recentScams.isNotEmpty()) {
                val latest = recentScams[0]
                scamMessage = latest.message
                scamType = latest.scamType
                confidence = latest.confidence
                
                // Format exact scam detection timestamp
                val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                val timeFormat = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault())
                selectedDate = dateFormat.format(java.util.Date(latest.timestamp))
                selectedTime = timeFormat.format(java.util.Date(latest.timestamp))
            } else {
                scamMessage = "Example Phishing Text: Your Bank account has been blocked. Click http://bit.ly/sbi-verify to update KYC."
                scamType = "KYC Scam"
                confidence = 0.94
            }
        }

        initViews()
        
        // Setup Date and Time only if we didn't populate it from the database scam timestamp
        if (selectedDate.isEmpty()) {
            setupDateTime()
        } else {
            btnDate = findViewById(R.id.btnDate)
            btnTime = findViewById(R.id.btnTime)
            btnDate.text = "📅 Date: $selectedDate"
            btnTime.text = "🕐 Time: $selectedTime"
        }
        
        setupListeners()
        loadSavedPoliceStation()
    }

    private fun initViews() {
        tvReportContent = findViewById(R.id.tvReportContent)
        btnGenerate = findViewById(R.id.btnGenerate)
        btnShare = findViewById(R.id.btnShare)
        btnEditStation = findViewById(R.id.btnEditStation)
        progressBar = findViewById(R.id.progressBar)
        btnDate = findViewById(R.id.btnDate)
        btnTime = findViewById(R.id.btnTime)
    }

    private fun setupDateTime() {
        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
        selectedDate = dateFormat.format(calendar.time)
        selectedTime = timeFormat.format(calendar.time)

        btnDate.text = "📅 Date: $selectedDate"
        btnTime.text = "🕐 Time: $selectedTime"
    }

    private fun setupListeners() {
        btnDate.setOnClickListener { showDatePicker() }
        btnTime.setOnClickListener { showTimePicker() }
        btnEditStation.setOnClickListener { showPoliceStationDialog() }
        btnGenerate.setOnClickListener { generateReport() }
        btnShare.setOnClickListener { generateAndSharePDF() }  // Changed to PDF
    }

    private fun loadSavedPoliceStation() {
        val prefs = PreferenceManager(this)
        val savedName = prefs.getPoliceStationName()
        if (savedName.isNotEmpty()) {
            policeStation.name = savedName
            policeStation.address = prefs.getPoliceStationAddress()
            policeStation.phone = prefs.getPoliceStationPhone()
            policeStation.email = prefs.getPoliceStationEmail()
            policeStation.jurisdiction = prefs.getPoliceStationJurisdiction()
        }
        generateReport()
    }

    private fun showDatePicker() {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, day ->
                selectedDate = "$day/${month + 1}/$year"
                btnDate.text = "📅 Date: $selectedDate"
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showTimePicker() {
        val calendar = Calendar.getInstance()
        TimePickerDialog(
            this,
            { _, hour, minute ->
                val ampm = if (hour >= 12) "PM" else "AM"
                val hour12 = if (hour % 12 == 0) 12 else hour % 12
                selectedTime = String.format(java.util.Locale.getDefault(), "%02d:%02d %s", hour12, minute, ampm)
                btnTime.text = "🕐 Time: $selectedTime"
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    private fun showPoliceStationDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_police_station, null)
        val etName = dialogView.findViewById<EditText>(R.id.etPoliceName)
        val etAddress = dialogView.findViewById<EditText>(R.id.etPoliceAddress)
        val etPhone = dialogView.findViewById<EditText>(R.id.etPolicePhone)
        val etEmail = dialogView.findViewById<EditText>(R.id.etPoliceEmail)
        val etJurisdiction = dialogView.findViewById<EditText>(R.id.etPoliceJurisdiction)

        etName.setText(policeStation.name)
        etAddress.setText(policeStation.address)
        etPhone.setText(policeStation.phone)
        etEmail.setText(policeStation.email)
        etJurisdiction.setText(policeStation.jurisdiction)

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("Edit Police Station Details")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                policeStation.name = etName.text.toString()
                policeStation.address = etAddress.text.toString()
                policeStation.phone = etPhone.text.toString()
                policeStation.email = etEmail.text.toString()
                policeStation.jurisdiction = etJurisdiction.text.toString()

                val prefs = PreferenceManager(this)
                prefs.setPoliceStationName(policeStation.name)
                prefs.setPoliceStationAddress(policeStation.address)
                prefs.setPoliceStationPhone(policeStation.phone)
                prefs.setPoliceStationEmail(policeStation.email)
                prefs.setPoliceStationJurisdiction(policeStation.jurisdiction)

                generateReport()
                Toast.makeText(this, "Police station saved!", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()
    }

    private fun generateReport() {
        try {
            val prefs = PreferenceManager(this)
            val userName = prefs.getUserName().ifEmpty { "User" }
            val userPhone = prefs.getMobile().ifEmpty { "Not provided" }
            val villageName = prefs.getVillageName().ifEmpty { "Not set" }
            val pincode = prefs.getPincode().ifEmpty { "Not set" }

            val reportId = "CR/GRAMAI/${System.currentTimeMillis().toString().takeLast(8)}"

            val report = buildString {
                appendLine("                 FORM-A: CYBER CRIME REPORT")
                appendLine("             (INTEGRATED CYBER CRIME CELL, INDIA)")
                appendLine("           AUTO-GENERATED VIA GRAMAI SECURITY SHIELD")
                appendLine("================================================================")
                appendLine("REPORT REFERENCE:")
                appendLine("----------------------------------------------------------------")
                appendLine("Report ID         : $reportId")
                appendLine("Filing Date/Time  : $selectedDate at $selectedTime")
                appendLine("Origin Village    : $villageName (PIN: $pincode)")
                appendLine("================================================================")
                appendLine("I. COMPLAINANT (VICTIM) DETAILS:")
                appendLine("----------------------------------------------------------------")
                appendLine("Full Name         : $userName")
                appendLine("Contact Phone     : $userPhone")
                appendLine("Village ID        : ${prefs.getVillageId().ifEmpty { "Not set" }}")
                appendLine("Permanent Village : $villageName")
                appendLine("Postal Pincode    : $pincode")
                appendLine("================================================================")
                appendLine("II. OFFENSE EVIDENCE (SCAM INTERCEPTED):")
                appendLine("----------------------------------------------------------------")
                appendLine("Suspected Category: $scamType")
                appendLine("Scan Confidence   : ${(confidence * 100).toInt()}% (ML Inference Verified)")
                appendLine("Exact Message Body: \"$scamMessage\"")
                appendLine("================================================================")
                appendLine("III. JURISDICTION & POLICE ACTION:")
                appendLine("----------------------------------------------------------------")
                appendLine("Receiving Station : ${policeStation.name}")
                appendLine("Station Address   : ${policeStation.address}")
                appendLine("Station Phone     : ${policeStation.phone}")
                appendLine("Station Email     : ${policeStation.email}")
                appendLine("================================================================")
                appendLine("                          DECLARATION")
                appendLine("I hereby declare that the details provided above are true and ")
                appendLine("authentic to the best of my knowledge. This incident report is")
                appendLine("digitally generated by the GramAI Cyber Shield system.")
                appendLine()
                appendLine("[Digitally Verified Signature]        [Jurisdictional Seal]")
                appendLine("GramAI Cyber Protection Shield        Duty Officer Stamp")
            }

            tvReportContent.text = report
            btnShare.isEnabled = true
            Toast.makeText(this, "Incident report compiled!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error generating report: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // ============================================
    // ADD THIS FUNCTION - PDF Generation
    // ============================================
    private fun generateAndSharePDF() {
        try {
            val prefs = PreferenceManager(this)

            val data = PDFReportGenerator.ReportData(
                reportId = System.currentTimeMillis().toString(),
                date = selectedDate,
                time = selectedTime,
                victimName = prefs.getUserName().ifEmpty { "User" },
                victimPhone = prefs.getMobile().ifEmpty { "Not provided" },
                victimVillage = prefs.getVillageName().ifEmpty { "Not set" },
                victimPincode = prefs.getPincode().ifEmpty { "Not set" },
                victimVillageId = prefs.getVillageId().ifEmpty { "Not set" },
                scamType = scamType,
                scamConfidence = confidence,
                scamMessage = scamMessage,
                policeStation = policeStation.name,
                policeAddress = policeStation.address,
                policePhone = policeStation.phone,
                policeEmail = policeStation.email
            )

            val pdfGenerator = PDFReportGenerator(this)
            val pdfFile = pdfGenerator.generatePDF(data)

            if (pdfFile != null) {
                pdfGenerator.sharePDF(pdfFile)
                Toast.makeText(this, "PDF Report generated!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Failed to generate PDF", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}