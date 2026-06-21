package com.noor.thundermap

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class FaultDetailsActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore

    companion object {
        const val EXTRA_FAULT_ID = "fault_id"
        const val EXTRA_INCIDENT_TYPE = "incident_type"
        const val EXTRA_DESCRIPTION = "description"
        const val EXTRA_ADDRESS = "address"
        const val EXTRA_STATUS = "status"
        const val EXTRA_REFERENCE_ID = "reference_id"
        const val EXTRA_REPORTED_AT = "reported_at"
        const val EXTRA_LATITUDE = "latitude"
        const val EXTRA_LONGITUDE = "longitude"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fault_details)

        firestore = FirebaseFirestore.getInstance()

        setupClickListeners()
        loadFaultDetails()
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        findViewById<ImageView>(R.id.btnShare).setOnClickListener {
            shareFault()
        }

        findViewById<Button>(R.id.btnConfirm).setOnClickListener {
            Toast.makeText(this, "Confirmed! Thank you for verifying.", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnNavigate).setOnClickListener {
            navigateToFault()
        }
    }

    private fun loadFaultDetails() {
        val incidentType = intent.getStringExtra(EXTRA_INCIDENT_TYPE) ?: "Unknown Fault"
        val description = intent.getStringExtra(EXTRA_DESCRIPTION) ?: ""
        val address = intent.getStringExtra(EXTRA_ADDRESS) ?: "Location not available"
        val status = intent.getStringExtra(EXTRA_STATUS) ?: "Reported"
        val referenceId = intent.getIntExtra(EXTRA_REFERENCE_ID, 0)
        val reportedAt = intent.getLongExtra(EXTRA_REPORTED_AT, System.currentTimeMillis())

        // Update UI
        findViewById<TextView>(R.id.faultTitle).text = incidentType
        findViewById<TextView>(R.id.faultId).text = "#ID-$referenceId"
        findViewById<TextView>(R.id.faultAddress).text = address
        findViewById<TextView>(R.id.faultDescription).text = description.ifEmpty { 
            "No additional details provided for this fault report." 
        }

        // Time ago
        val timeAgo = getTimeAgo(Date(reportedAt))
        findViewById<TextView>(R.id.faultTime).text = timeAgo

        // Timeline reported time
        val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' hh:mm a", Locale.getDefault())
        findViewById<TextView>(R.id.timelineReportedTime).text = dateFormat.format(Date(reportedAt))

        // Update status display
        updateStatusDisplay(status)
    }

    private fun updateStatusDisplay(status: String) {
        val statusText = findViewById<TextView>(R.id.statusText)
        val statusDot = findViewById<android.view.View>(R.id.statusDot)

        when (status.lowercase()) {
            "reported" -> {
                statusText.text = "REPORTED"
                statusText.setTextColor(getColor(R.color.cyan_400))
            }
            "investigating" -> {
                statusText.text = "INVESTIGATING"
                statusText.setTextColor(0xFFEAB308.toInt())
            }
            "resolved" -> {
                statusText.text = "RESOLVED"
                statusText.setTextColor(0xFF22C55E.toInt())
            }
            else -> {
                statusText.text = status.uppercase()
            }
        }
    }

    private fun getTimeAgo(date: Date): String {
        val now = System.currentTimeMillis()
        val diff = now - date.time

        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)

        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> SimpleDateFormat("MMM dd", Locale.getDefault()).format(date)
        }
    }

    private fun shareFault() {
        val incidentType = intent.getStringExtra(EXTRA_INCIDENT_TYPE) ?: "Fault"
        val address = intent.getStringExtra(EXTRA_ADDRESS) ?: ""
        val referenceId = intent.getIntExtra(EXTRA_REFERENCE_ID, 0)

        val shareText = """
            ⚡ ThunderMap Fault Report
            
            Type: $incidentType
            Reference: #ID-$referenceId
            Location: $address
            
            Report faults at ThunderMap app
        """.trimIndent()

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(Intent.createChooser(shareIntent, "Share Fault Report"))
    }

    private fun navigateToFault() {
        val latitude = intent.getDoubleExtra(EXTRA_LATITUDE, 0.0)
        val longitude = intent.getDoubleExtra(EXTRA_LONGITUDE, 0.0)

        if (latitude != 0.0 && longitude != 0.0) {
            val uri = Uri.parse("google.navigation:q=$latitude,$longitude")
            val mapIntent = Intent(Intent.ACTION_VIEW, uri)
            mapIntent.setPackage("com.google.android.apps.maps")

            if (mapIntent.resolveActivity(packageManager) != null) {
                startActivity(mapIntent)
            } else {
                // Fallback to browser
                val browserUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude")
                startActivity(Intent(Intent.ACTION_VIEW, browserUri))
            }
        } else {
            Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show()
        }
    }
}
