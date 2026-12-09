package com.devasya.expensetracker

import android.graphics.Color
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(48, 96, 48, 48)
        }

        val tv = TextView(this).apply {
            text = "Auto Expense Tracker Ready"
            textSize = 22f
            setTextColor(Color.BLACK)
        }

        layout.addView(tv)
        setContentView(layout)
    }
}
