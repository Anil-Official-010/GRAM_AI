package com.gramai.app

import android.graphics.*
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import com.gramai.app.data.ScamDatabase

class StatsFragment : Fragment() {

    private lateinit var tvStatsScamsBlocked: TextView
    private lateinit var tvStatsMessagesScanned: TextView
    private lateinit var tvKycCount: TextView
    private lateinit var tvLotteryCount: TextView
    private lateinit var tvBankingCount: TextView
    private lateinit var tvOtherCount: TextView
    private lateinit var pieChartView: View
    private lateinit var histogramView: View
    private lateinit var btnStatsBroadcastLogs: android.widget.Button

    private lateinit var scamDatabase: ScamDatabase

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_stats, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        tvStatsScamsBlocked = view.findViewById(R.id.tvStatsScamsBlocked)
        tvStatsMessagesScanned = view.findViewById(R.id.tvStatsMessagesScanned)
        tvKycCount = view.findViewById(R.id.tvKycCount)
        tvLotteryCount = view.findViewById(R.id.tvLotteryCount)
        tvBankingCount = view.findViewById(R.id.tvBankingCount)
        tvOtherCount = view.findViewById(R.id.tvOtherCount)
        pieChartView = view.findViewById(R.id.pieChartView)
        histogramView = view.findViewById(R.id.histogramView)
        btnStatsBroadcastLogs = view.findViewById(R.id.btnStatsBroadcastLogs)

        scamDatabase = ScamDatabase(requireContext())
        
        btnStatsBroadcastLogs.setOnClickListener {
            startActivity(android.content.Intent(requireContext(), BroadcastLogsActivity::class.java))
        }

        updateStats()
        drawPieChart()
        drawHistogram()
    }

    override fun onResume() {
        super.onResume()
        updateStats()
        drawPieChart()
        drawHistogram()
    }

    private fun updateStats() {
        val scamCounts = scamDatabase.getScamTypeCounts()
        val totalScams = scamDatabase.getTotalScamsBlocked()

        val kycCount = scamCounts["KYC Scam"] ?: 0
        val lotteryCount = scamCounts["Lottery Scam"] ?: 0
        val bankingCount = scamCounts["Banking Scam"] ?: 0
        val otherCount = scamCounts["Suspicious Message"] ?: 0

        val prefs = com.gramai.app.utils.PreferenceManager(requireContext())
        tvStatsScamsBlocked.text = totalScams.toString()
        tvStatsMessagesScanned.text = (156 + prefs.getMessagesScanned()).toString()

        tvKycCount.text = kycCount.toString()
        tvLotteryCount.text = lotteryCount.toString()
        tvBankingCount.text = bankingCount.toString()
        tvOtherCount.text = otherCount.toString()
    }

    private fun drawPieChart() {
        val scamCounts = scamDatabase.getScamTypeCounts()
        val kyc = scamCounts["KYC Scam"] ?: 0
        val lottery = scamCounts["Lottery Scam"] ?: 0
        val banking = scamCounts["Banking Scam"] ?: 0
        val other = (scamCounts["Suspicious Message"] ?: 0) + 
                    (scamCounts["OTP Scam"] ?: 0) + 
                    (scamCounts["Job Scam"] ?: 0) + 
                    (scamCounts["Spam Call"] ?: 0) + 
                    (scamCounts["Blackmail/Harassment"] ?: 0)

        val total = (kyc + lottery + banking + other).toFloat()

        if (total == 0f) {
            // Show empty chart with message
            val bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = Color.LTGRAY
            paint.textSize = 20f
            canvas.drawText("No data yet", 100f, 150f, paint)
            pieChartView.background = android.graphics.drawable.BitmapDrawable(resources, bitmap)
            return
        }

        val bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val centerX = 150f
        val centerY = 150f
        val radius = 120f

        var startAngle = 0f

        // KYC Scams
        val kycSweep = (kyc / total) * 360
        paint.color = resources.getColor(R.color.chart_kyc, null)
        canvas.drawArc(centerX - radius, centerY - radius, centerX + radius, centerY + radius,
            startAngle, kycSweep, true, paint)
        startAngle += kycSweep

        // Lottery Scams
        val lotterySweep = (lottery / total) * 360
        paint.color = resources.getColor(R.color.chart_lottery, null)
        canvas.drawArc(centerX - radius, centerY - radius, centerX + radius, centerY + radius,
            startAngle, lotterySweep, true, paint)
        startAngle += lotterySweep

        // Banking Scams
        val bankingSweep = (banking / total) * 360
        paint.color = resources.getColor(R.color.chart_banking, null)
        canvas.drawArc(centerX - radius, centerY - radius, centerX + radius, centerY + radius,
            startAngle, bankingSweep, true, paint)
        startAngle += bankingSweep

        // Other Scams
        val otherSweep = (other / total) * 360
        paint.color = resources.getColor(R.color.chart_other, null)
        canvas.drawArc(centerX - radius, centerY - radius, centerX + radius, centerY + radius,
            startAngle, otherSweep, true, paint)

        // Draw center circle (donut hole effect)
        paint.color = Color.WHITE
        canvas.drawCircle(centerX, centerY, radius * 0.5f, paint)

        pieChartView.background = android.graphics.drawable.BitmapDrawable(resources, bitmap)
    }

    private fun drawHistogram() {
        val scamCounts = scamDatabase.getScamTypeCounts()
        val kyc = scamCounts["KYC Scam"] ?: 0
        val lottery = scamCounts["Lottery Scam"] ?: 0
        val banking = scamCounts["Banking Scam"] ?: 0
        val other = (scamCounts["Suspicious Message"] ?: 0) + 
                    (scamCounts["Spam Call"] ?: 0) + 
                    (scamCounts["Blackmail/Harassment"] ?: 0)
        val otp = scamCounts["OTP Scam"] ?: 0
        val job = scamCounts["Job Scam"] ?: 0

        val maxVal = maxOf(kyc, lottery, banking, other, otp, job, 1)
        
        val width = 800
        val height = 400
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }

        val padding = 60f
        val bottomY = height - padding
        val maxBarHeight = height - (padding * 2)
        val barWidth = 60f
        val gap = (width - (padding * 2) - (barWidth * 6)) / 5

        // Draw axes
        paint.color = Color.LTGRAY
        paint.strokeWidth = 4f
        canvas.drawLine(padding, padding, padding, bottomY, paint) // Y axis
        canvas.drawLine(padding, bottomY, width - padding, bottomY, paint) // X axis

        val data = listOf(
            Triple(kyc, resources.getColor(R.color.chart_kyc, null), "KYC"),
            Triple(lottery, resources.getColor(R.color.chart_lottery, null), "Lot"),
            Triple(banking, resources.getColor(R.color.chart_banking, null), "Bank"),
            Triple(otp, resources.getColor(R.color.warning, null), "OTP"),
            Triple(job, resources.getColor(R.color.info, null), "Job"),
            Triple(other, resources.getColor(R.color.chart_other, null), "Oth")
        )

        var currentX = padding + 20f

        for ((value, color, label) in data) {
            val barHeight = (value.toFloat() / maxVal) * maxBarHeight
            paint.color = color
            
            if (value > 0) {
                canvas.drawRect(currentX, bottomY - barHeight, currentX + barWidth, bottomY, paint)
                // Draw value
                canvas.drawText(value.toString(), currentX + (barWidth / 2), bottomY - barHeight - 10f, textPaint)
            }
            
            // Draw label
            canvas.drawText(label, currentX + (barWidth / 2), bottomY + 30f, textPaint)
            
            currentX += barWidth + gap
        }

        histogramView.background = android.graphics.drawable.BitmapDrawable(resources, bitmap)
    }
}