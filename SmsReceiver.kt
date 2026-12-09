package com.devasya.expensetracker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (Telephony.Sms.Intents.SMS_RECEIVED_ACTION != intent.action) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val fullBody = StringBuilder()
        for (sms in messages) {
            fullBody.append(sms.messageBody ?: "")
        }

        val bodyText = fullBody.toString()
        val amount = extractDebitedAmount(bodyText) ?: return

        val prefs = context.getSharedPreferences("expense_prefs", Context.MODE_PRIVATE)
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

        val storedDay = prefs.getString("last_day", "")
        val storedMonth = prefs.getString("last_month", "")

        var dayTotal = if (storedDay == todayKey) prefs.getFloat("day_total", 0f) else 0f
        var monthTotal = if (storedMonth == monthKey) prefs.getFloat("month_total", 0f) else 0f

        dayTotal += amount.toFloat()
        monthTotal += amount.toFloat()

        val currentLog = if (storedMonth == monthKey) prefs.getString("recent_log", "") ?: "" else ""
        val timeStamp = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date())
        val updatedLog = ("₹${String.format(Locale.US, "%.2f", amount)} ($timeStamp)\n$currentLog").take(2000)

        prefs.edit()
            .putString("last_day", todayKey)
            .putString("last_month", monthKey)
            .putFloat("day_total", dayTotal)
            .putFloat("month_total", monthTotal)
            .putString("recent_log", updatedLog)
            .apply()
    }

    private fun extractDebitedAmount(text: String): Double? {
        val lower = text.lowercase(Locale.getDefault())
        val debitKeywords = listOf("debited", "debit", "spent", "paid", "withdrawn", "purchase", "sent")
        val hasDebitKeyword = debitKeywords.any { lower.contains(it) }
        val isCreditOnly = lower.contains("credited") && !hasDebitKeyword
        if (!hasDebitKeyword || isCreditOnly) return null

        val patterns = listOf(
            "(?:rs\.?|inr|₹)\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)",
            "([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*(?:rs\.?|inr|₹)"
        )

        for (regex in patterns) {
            val matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(text)
            if (matcher.find()) {
                val rawNum = matcher.group(1)?.replace(",", "") ?: continue
                val parsed = rawNum.toDoubleOrNull()
                if (parsed != null && parsed > 0.0) {
                    return parsed
                }
            }
        }
        return null
    }
}
