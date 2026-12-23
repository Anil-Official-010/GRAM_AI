package com.gramai.app

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.gramai.app.data.ScamDatabase
import com.gramai.app.utils.PreferenceManager

class SocialAgentFragment : Fragment() {

    private lateinit var swInstagram: Switch
    private lateinit var swWhatsapp: Switch
    private lateinit var swGraphics: Switch
    private lateinit var tvReelVillage: TextView
    private lateinit var tvReelSender: TextView
    private lateinit var tvReelMessage: TextView
    private lateinit var btnTestPost: Button
    private lateinit var pbPost: ProgressBar
    private lateinit var tvPostStatus: TextView
    private lateinit var llSocialFeed: LinearLayout

    private lateinit var prefs: PreferenceManager
    private lateinit var scamDb: ScamDatabase

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_social_agent, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        prefs = PreferenceManager(requireContext())
        scamDb = ScamDatabase(requireContext())

        // Bind Views
        swInstagram = view.findViewById(R.id.swInstagram)
        swWhatsapp = view.findViewById(R.id.swWhatsapp)
        swGraphics = view.findViewById(R.id.swGraphics)
        tvReelVillage = view.findViewById(R.id.tvReelVillage)
        tvReelSender = view.findViewById(R.id.tvReelSender)
        tvReelMessage = view.findViewById(R.id.tvReelMessage)
        btnTestPost = view.findViewById(R.id.btnTestPost)
        pbPost = view.findViewById(R.id.pbPost)
        tvPostStatus = view.findViewById(R.id.tvPostStatus)
        llSocialFeed = view.findViewById(R.id.llSocialFeed)

        // Load Switch configurations
        swInstagram.isChecked = prefs.isAutoBlockEnabled() // Reuse or default to true
        swWhatsapp.isChecked = prefs.areNotificationsEnabled() // Reuse or default to true

        // Configure listener to save settings
        swInstagram.setOnCheckedChangeListener { _, isChecked ->
            Toast.makeText(requireContext(), "Instagram Agent: " + if (isChecked) "Enabled" else "Disabled", Toast.LENGTH_SHORT).show()
        }
        swWhatsapp.setOnCheckedChangeListener { _, isChecked ->
            Toast.makeText(requireContext(), "WhatsApp Broadcast: " + if (isChecked) "Enabled" else "Disabled", Toast.LENGTH_SHORT).show()
        }

        // Setup live preview card using latest blocked scam
        setupLivePreview()

        // Populate initial mock social broadcasts feed
        populateMockFeed()

        // Configure Test Reel button listener
        btnTestPost.setOnClickListener {
            runSimulatedReelUpload()
        }
    }

    private fun setupLivePreview() {
        val villageName = prefs.getVillageName().ifEmpty { "Indiranagar" }
        tvReelVillage.text = "📍 Target Area: $villageName Village"

        val recent = scamDb.getRecentScams(1)
        if (recent.isNotEmpty()) {
            val scam = recent[0]
            tvReelSender.text = "From Intercepted Number: " + (scam.sender ?: "Unknown Scammer")
            tvReelMessage.text = scam.message
        } else {
            tvReelSender.text = "From Intercepted Number: +91 98765 43210"
            tvReelMessage.text = "Urgent: Your Electricity bill has not been updated. Click to pay now http://electricity-update.com/bill or power will be disconnected."
        }
    }

    private fun populateMockFeed() {
        llSocialFeed.removeAllViews()
        val villageName = prefs.getVillageName().ifEmpty { "Indiranagar" }
        
        // Add some premium realistic looking previous feeds
        addFeedItem(
            title = "🚨 Fake Power Bill Scam Blocked in $villageName",
            views = "4,200",
            engagement = "950",
            time = "2 hours ago"
        )
        addFeedItem(
            title = "⚠️ Phishing KYC Alert Blocked in $villageName",
            views = "1,850",
            engagement = "420",
            time = "1 day ago"
        )
        addFeedItem(
            title = "🛑 Fake Lottery Scam Intercepted in $villageName",
            views = "6,100",
            engagement = "2.1K",
            time = "3 days ago"
        )
    }

    private fun addFeedItem(title: String, views: String, engagement: String, time: String) {
        val context = requireContext()
        val card = androidx.cardview.widget.CardView(context).apply {
            useCompatPadding = true
            radius = 12f
            cardElevation = 2f
            setCardBackgroundColor(ContextCompat.getColor(context, R.color.card_bg))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(0, 0, 0, 16)
            }
        }

        val layout = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }

        val tvTitle = TextView(context).apply {
            text = title
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.text_primary))
        }

        val tvStats = TextView(context).apply {
            text = "📊 $views views • 💖 $engagement likes & shares"
            textSize = 11f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(ContextCompat.getColor(context, R.color.primary))
            setPadding(0, 8, 0, 0)
        }

        val tvTime = TextView(context).apply {
            text = "🕐 Broadcast Stream Active • $time"
            textSize = 10f
            setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            setPadding(0, 4, 0, 0)
        }

        layout.addView(tvTitle)
        layout.addView(tvStats)
        layout.addView(tvTime)
        card.addView(layout)

        llSocialFeed.addView(card, 0) // Add at top
    }

    private fun runSimulatedReelUpload() {
        btnTestPost.isEnabled = false
        pbPost.visibility = View.VISIBLE
        tvPostStatus.visibility = View.VISIBLE

        val handler = Handler(Looper.getMainLooper())
        
        val stages = listOf(
            "🖼️ Rendering layout graphic card..." to 800L,
            "🎨 Customizing warning watermark..." to 1600L,
            "⚡ Compiling video assets for Instagram..." to 2400L,
            "🚀 Uploading Reel warning card via Graph API..." to 3200L,
            "✅ warning Reel Broadcast Live! (ID: reel_98f921f)" to 4000L
        )

        stages.forEach { (text, delay) ->
            handler.postDelayed({
                tvPostStatus.text = text
                if (delay == 4000L) {
                    pbPost.visibility = View.GONE
                    btnTestPost.isEnabled = true
                    
                    // Show success check
                    Toast.makeText(context, "📢 Instagram Reel warning Broadcasted!", Toast.LENGTH_LONG).show()
                    
                    // Add newly generated Reel to the active list
                    val villageName = prefs.getVillageName().ifEmpty { "Indiranagar" }
                    val currentScamText = tvReelMessage.text.toString().take(25) + "..."
                    addFeedItem(
                        title = "🚨 Intercepted: \"$currentScamText\" Blocked in $villageName",
                        views = "1",
                        engagement = "0",
                        time = "Just now"
                    )
                }
            }, delay)
        }
    }
}
