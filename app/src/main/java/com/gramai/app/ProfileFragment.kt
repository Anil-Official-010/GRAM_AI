package com.gramai.app

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.gramai.app.data.ScamDatabase
import com.gramai.app.utils.PreferenceManager

class ProfileFragment : Fragment() {

    private lateinit var tvProfileName: TextView
    private lateinit var tvProfileMobile: TextView
    private lateinit var tvProfileUserId: TextView
    private lateinit var tvProfilePhoneValue: TextView
    private lateinit var tvProfileVillageId: TextView
    private lateinit var tvProfileVillage: TextView
    private lateinit var tvProfilePincode: TextView
    private lateinit var tvProfilePlace: TextView
    private lateinit var tvProfileLanguage: TextView
    private lateinit var tvProfileScamsBlocked: TextView
    private lateinit var tvProfileMessagesScanned: TextView
    private lateinit var btnEditProfile: Button
    private lateinit var btnProfileBroadcastLogs: Button
    private lateinit var btnLogout: Button

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvProfileMobile = view.findViewById(R.id.tvProfileMobile)
        tvProfileUserId = view.findViewById(R.id.tvProfileUserId)
        tvProfilePhoneValue = view.findViewById(R.id.tvProfilePhoneValue)
        tvProfileVillageId = view.findViewById(R.id.tvProfileVillageId)
        tvProfileVillage = view.findViewById(R.id.tvProfileVillage)
        tvProfilePincode = view.findViewById(R.id.tvProfilePincode)
        tvProfilePlace = view.findViewById(R.id.tvProfilePlace)
        tvProfileLanguage = view.findViewById(R.id.tvProfileLanguage)
        tvProfileScamsBlocked = view.findViewById(R.id.tvProfileScamsBlocked)
        tvProfileMessagesScanned = view.findViewById(R.id.tvProfileMessagesScanned)
        btnEditProfile = view.findViewById(R.id.btnEditProfile)
        btnProfileBroadcastLogs = view.findViewById(R.id.btnProfileBroadcastLogs)
        btnLogout = view.findViewById(R.id.btnLogout)

        val prefs = PreferenceManager(requireContext())

        // Load profile data
        val mobile = prefs.getMobile()
        tvProfileName.text = prefs.getUserName().ifEmpty { "User" }
        tvProfileMobile.text = if (mobile.isNotEmpty()) "+91 $mobile" else "Not set"
        tvProfilePhoneValue.text = if (mobile.isNotEmpty()) "+91 $mobile" else "Not set"
        tvProfileUserId.text = prefs.getUserId().ifEmpty { "Not set" }
        tvProfileVillageId.text = prefs.getVillageId().ifEmpty { "Not set" }
        tvProfileVillage.text = prefs.getVillageName().ifEmpty { "Not set" }
        tvProfilePincode.text = prefs.getPincode().ifEmpty { "Not set" }
        tvProfilePlace.text = prefs.getPlace().ifEmpty { "Not set" }

        val currentLang = prefs.getLanguage()
        val langName = when (currentLang) {
            "hi" -> "हिंदी (Hindi)"
            "kn" -> "ಕನ್ನಡ (Kannada)"
            "mr" -> "मराठी (Marathi)"
            "bn" -> "বাংলা (Bengali)"
            "te" -> "తెలుగు (Telugu)"
            "ta" -> "தமிழ் (Tamil)"
            else -> "English"
        }
        tvProfileLanguage.text = langName
        
        btnEditProfile.setOnClickListener {
            startActivity(Intent(requireContext(), EditProfileActivity::class.java))
        }

        btnProfileBroadcastLogs.setOnClickListener {
            startActivity(Intent(requireContext(), BroadcastLogsActivity::class.java))
        }

        btnLogout.setOnClickListener {
            prefs.clear()
            startActivity(Intent(requireContext(), OtpLoginActivity::class.java))
            requireActivity().finish()
            Toast.makeText(requireContext(), "Logged out successfully", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onResume() {
        super.onResume()
        loadStats()
    }

    private fun loadStats() {
        if (isAdded) {
            val prefs = PreferenceManager(requireContext())
            val scamDatabase = ScamDatabase(requireContext())
            val totalScams = maxOf(scamDatabase.getTotalScamsBlocked(), prefs.getScamsBlocked())
            tvProfileScamsBlocked.text = totalScams.toString()
            tvProfileMessagesScanned.text = (156 + prefs.getMessagesScanned()).toString()
        }
    }
}