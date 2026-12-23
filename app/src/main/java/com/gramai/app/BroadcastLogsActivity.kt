package com.gramai.app

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.gramai.app.data.ScamDatabase
import java.text.SimpleDateFormat
import java.util.*

class BroadcastLogsActivity : AppCompatActivity() {

    private lateinit var listViewBroadcasts: ListView
    private lateinit var llEmptyState: LinearLayout
    private lateinit var btnBack: ImageButton
    private lateinit var scamDatabase: ScamDatabase
    private var expandedPositions = mutableSetOf<Int>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_broadcast_logs)

        listViewBroadcasts = findViewById(R.id.listViewBroadcasts)
        llEmptyState = findViewById(R.id.llEmptyState)
        btnBack = findViewById(R.id.btnBack)
        scamDatabase = ScamDatabase(this)

        btnBack.setOnClickListener {
            finish()
        }

        loadRecords()
    }

    private fun loadRecords() {
        val records = scamDatabase.getAllBroadcastRecords()
        if (records.isEmpty()) {
            llEmptyState.visibility = View.VISIBLE
            listViewBroadcasts.visibility = View.GONE
        } else {
            llEmptyState.visibility = View.GONE
            listViewBroadcasts.visibility = View.VISIBLE
            val adapter = BroadcastAdapter(records)
            listViewBroadcasts.adapter = adapter
        }
    }

    inner class BroadcastAdapter(private val list: List<ScamDatabase.BroadcastRecord>) : BaseAdapter() {
        override fun getCount(): Int = list.size
        override fun getItem(position: Int): Any = list[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.item_broadcast_record, parent, false)
            val record = getItem(position) as ScamDatabase.BroadcastRecord

            val tvScamType = view.findViewById<TextView>(R.id.tvScamType)
            val tvAlertMessage = view.findViewById<TextView>(R.id.tvAlertMessage)
            val tvVillageName = view.findViewById<TextView>(R.id.tvVillageName)
            val tvRecipientCount = view.findViewById<TextView>(R.id.tvRecipientCount)
            val tvTimestamp = view.findViewById<TextView>(R.id.tvTimestamp)
            val tvRecipientsList = view.findViewById<TextView>(R.id.tvRecipientsList)

            tvScamType.text = "${record.scamType} Alert"
            tvAlertMessage.text = record.message
            tvVillageName.text = "📍 ${record.villageName}"
            tvRecipientCount.text = "👥 ${record.recipientCount} warned"

            // Format date
            val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            tvTimestamp.text = sdf.format(Date(record.timestamp))

            // Set recipients names text
            tvRecipientsList.text = "📋 Recipients list:\n${record.recipientsList.replace(", ", "\n• ").let { "• $it" }}"

            // Show/hide recipients list depending on expanded position
            if (expandedPositions.contains(position)) {
                tvRecipientsList.visibility = View.VISIBLE
            } else {
                tvRecipientsList.visibility = View.GONE
            }

            // Clicking the card toggles the recipient list visibility
            view.setOnClickListener {
                if (expandedPositions.contains(position)) {
                    expandedPositions.remove(position)
                } else {
                    expandedPositions.add(position)
                }
                notifyDataSetChanged()
            }

            return view
        }
    }
}
