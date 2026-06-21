package com.noor.thundermap

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LocationErrorActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_location_error)

        setupClickListeners()
        setupBottomNavigation()
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        findViewById<ImageView>(R.id.btnHelp).setOnClickListener {
            Toast.makeText(this, "Help - Coming soon", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnEnableLocation).setOnClickListener {
            openLocationSettings()
        }

        findViewById<Button>(R.id.btnReportManually).setOnClickListener {
            startActivity(Intent(this, ReportFaultActivity::class.java))
        }
    }

    private fun openLocationSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = Uri.fromParts("package", packageName, null)
        startActivity(intent)
    }

    private fun setupBottomNavigation() {
        findViewById<LinearLayout>(R.id.navHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }

        findViewById<LinearLayout>(R.id.navMap).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        findViewById<LinearLayout>(R.id.navReport).setOnClickListener {
            startActivity(Intent(this, ReportFaultActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.navHistoryDark).setOnClickListener {
            Toast.makeText(this, "History", Toast.LENGTH_SHORT).show()
        }

        findViewById<LinearLayout>(R.id.navProfileDark).setOnClickListener {
            Toast.makeText(this, "Profile", Toast.LENGTH_SHORT).show()
        }
    }
}
