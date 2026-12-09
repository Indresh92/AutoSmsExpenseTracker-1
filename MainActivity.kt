package com.devasya.expensetracker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvDayTotal: TextView
    private lateinit var tvMonthTotal: TextView
    private lateinit var tvPermissionStatus: TextView
    private lateinit var tvRecentLog: TextView

    private val smsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        refreshUi()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            val scrollView = ScrollView(this).apply {
                setBackgroundColor(Color.parseColor("#F5F7FA"))
            }

            val root = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(48, 64, 48, 64)
            }

            val title = TextView(this).apply {
                text = "Auto Expense Tracker"
                textSize = 24f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#111827"))
            }

            val subtitle = TextView(this).apply {
                text = "Bank & UPI Debit SMS Tracker"
                textSize = 14f
                setTextColor(Color.parseColor("#4B5563"))
                setPadding(0, 8, 0, 24)
            }

            tvPermissionStatus = TextView(this).apply {
                textSize = 13f
                setPadding(24, 16, 24, 16)
                setBackgroundColor(Color.parseColor("#E5E7EB"))
                setTextColor(Color.parseColor("#1F2937"))
            }

            val btnGrant = Button(this).apply {
                text = "Grant SMS Permission"
                setOnClickListener { requestSmsPermissions() }
            }

            val btnRefresh = Button(this).apply {
                text = "Refresh Totals"
                setOnClickListener { refreshUi() }
            }

            val buttonRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 16, 0, 28)
                addView(btnGrant)
                addView(btnRefresh)
            }

            tvDayTotal = TextView(this).apply {
                text = "Today's Expense: ₹0.00"
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#0F766E"))
                setPadding(28, 28, 28, 28)
                setBackgroundColor(Color.WHITE)
            }

            val spacer = LinearLayout(this).apply {
                minimumHeight = 20
            }

            tvMonthTotal = TextView(this).apply {
                text = "This Month's Expense: ₹0.00"
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#1D4ED8"))
                setPadding(28, 28, 28, 28)
                setBackgroundColor(Color.WHITE)
            }

            val logHeader = TextView(this).apply {
                text = "Recent Detected Debits"
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#111827"))
                setPadding(0, 32, 0, 12)
            }

            tvRecentLog = TextView(this).apply {
                text = "No debit SMS recorded yet."
                textSize = 14f
                setTextColor(Color.parseColor("#374151"))
                setBackgroundColor(Color.WHITE)
                setPadding(24, 24, 24, 24)
                gravity = Gravity.START
            }

            root.addView(title)
            root.addView(subtitle)
            root.addView(tvPermissionStatus)
            root.addView(buttonRow)
            root.addView(tvDayTotal)
            root.addView(spacer)
            root.addView(tvMonthTotal)
            root.addView(logHeader)
            root.addView(tvRecentLog)

            scrollView.addView(root)
            setContentView(scrollView)

            refreshUi()
        } catch (e: Exception) {
            Toast.makeText(this, "Startup error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onResume() {
        super.onResume()
        try {
            refreshUi()
        } catch (_: Exception) {
        }
    }

    private fun requestSmsPermissions() {
        val perms = arrayOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS
        )
        smsPermissionLauncher.launch(perms)
    }

    private fun hasSmsPermissions(): Boolean {
        val receiveGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED
        val readGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        return receiveGranted && readGranted
    }

    private fun refreshUi() {
        val prefs = getSharedPreferences("expense_prefs", Context.MODE_PRIVATE)
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

        val storedDay = prefs.getString("last_day", "")
        val storedMonth = prefs.getString("last_month", "")

        val dayTotal = if (storedDay == todayKey) prefs.getFloat("day_total", 0f) else 0f
        val monthTotal = if (storedMonth == monthKey) prefs.getFloat("month_total", 0f) else 0f
        val recentLog = if (storedMonth == monthKey) prefs.getString("recent_log", "") ?: "" else ""

        tvDayTotal.text = "Today's Expense: ₹${String.format(Locale.US, "%.2f", dayTotal)}"
        tvMonthTotal.text = "This Month's Expense: ₹${String.format(Locale.US, "%.2f", monthTotal)}"
        tvRecentLog.text = if (recentLog.isBlank()) "No debit SMS recorded yet." else recentLog.trim()

        if (hasSmsPermissions()) {
            tvPermissionStatus.text = "SMS Permission: Allowed (Auto-tracking active)"
            tvPermissionStatus.setTextColor(Color.parseColor("#065F46"))
            tvPermissionStatus.setBackgroundColor(Color.parseColor("#D1FAE5"))
        } else {
            val apiNote = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                "If blocked on Android 13+, tap ⋮ > Allow restricted settings in App Info."
            } else {
                "Tap Grant SMS Permission to enable automatic tracking."
            }
            tvPermissionStatus.text = "SMS Permission: Not Granted. $apiNote"
            tvPermissionStatus.setTextColor(Color.parseColor("#991B1B"))
            tvPermissionStatus.setBackgroundColor(Color.parseColor("#FEE2E2"))
        }
    }
}
