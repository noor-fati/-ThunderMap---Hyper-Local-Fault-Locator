package com.noor.thundermap

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_home)

        setupButtons()
        setupBottomNavigation()
    }

    private fun setupButtons() {
        findViewById<Button>(R.id.btnReportFault).setOnClickListener {
            startActivity(Intent(this, ReportFaultActivity::class.java))
        }

        findViewById<Button>(R.id.btnViewMap).setOnClickListener {
            startActivity(Intent(this, MapActivity::class.java))
        }
    }

    private fun setupBottomNavigation() {
        findViewById<LinearLayout>(R.id.navHome).setOnClickListener {
            // Already on home
        }

        findViewById<LinearLayout>(R.id.navHistory).setOnClickListener {
            Toast.makeText(this, "History", Toast.LENGTH_SHORT).show()
        }

        findViewById<FrameLayout>(R.id.fabQrScanner).setOnClickListener {
            Toast.makeText(this, "QR Scanner", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.navAlerts).setOnClickListener {
            Toast.makeText(this, "Alerts", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.navProfile).setOnClickListener {
            Toast.makeText(this, "Profile", Toast.LENGTH_SHORT).show()
        }
    }
}
