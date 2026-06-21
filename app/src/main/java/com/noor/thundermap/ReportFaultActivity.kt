package com.noor.thundermap

import android.Manifest
import android.app.Dialog
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.location.Geocoder
import android.os.Bundle
import android.view.View
import android.view.Window
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.noor.thundermap.model.FaultReport
import java.util.Locale
import kotlin.random.Random

class ReportFaultActivity : AppCompatActivity() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var firestore: FirebaseFirestore
    private lateinit var locationText: TextView
    private lateinit var gpsBadge: LinearLayout
    private lateinit var spinnerFaultType: Spinner
    private lateinit var editDescription: EditText

    private var currentLatitude: Double = 0.0
    private var currentLongitude: Double = 0.0
    private var currentAddress: String = ""

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            getCurrentLocation()
        } else {
            locationText.text = getString(R.string.detecting_location)
            Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_report_fault)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        firestore = FirebaseFirestore.getInstance()

        initViews()
        setupSpinner()
        setupClickListeners()
        requestLocationPermission()
    }

    private fun initViews() {
        locationText = findViewById(R.id.locationText)
        gpsBadge = findViewById(R.id.gpsBadge)
        spinnerFaultType = findViewById(R.id.spinnerFaultType)
        editDescription = findViewById(R.id.editDescription)
    }

    private fun setupSpinner() {
        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.fault_types,
            android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerFaultType.adapter = adapter
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener {
            finish()
        }

        findViewById<View>(R.id.btnSubmit).setOnClickListener {
            submitReport()
        }
    }

    private fun requestLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                getCurrentLocation()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    private fun getCurrentLocation() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                currentLatitude = location.latitude
                currentLongitude = location.longitude
                getAddressFromLocation(location.latitude, location.longitude)
            } else {
                locationText.text = "Unable to get location"
            }
        }.addOnFailureListener {
            locationText.text = "Location error"
        }
    }

    private fun getAddressFromLocation(latitude: Double, longitude: Double) {
        try {
            val geocoder = Geocoder(this, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(latitude, longitude, 1)
            if (!addresses.isNullOrEmpty()) {
                val address = addresses[0]
                val addressText = buildString {
                    address.thoroughfare?.let { append(it) }
                    address.subLocality?.let {
                        if (isNotEmpty()) append(", ")
                        append(it)
                    }
                    address.locality?.let {
                        if (isNotEmpty()) append(", ")
                        append(it)
                    }
                }
                currentAddress = addressText.ifEmpty { 
                    "${String.format(Locale.US, "%.4f", latitude)}, ${String.format(Locale.US, "%.4f", longitude)}"
                }
                locationText.text = currentAddress
                gpsBadge.visibility = View.VISIBLE
            } else {
                currentAddress = "${String.format(Locale.US, "%.4f", latitude)}, ${String.format(Locale.US, "%.4f", longitude)}"
                locationText.text = currentAddress
                gpsBadge.visibility = View.VISIBLE
            }
        } catch (e: Exception) {
            currentAddress = "${String.format(Locale.US, "%.4f", latitude)}, ${String.format(Locale.US, "%.4f", longitude)}"
            locationText.text = currentAddress
            gpsBadge.visibility = View.VISIBLE
        }
    }

    private fun submitReport() {
        val faultTypeIndex = spinnerFaultType.selectedItemPosition

        if (faultTypeIndex == 0) {
            Toast.makeText(this, "Please select an incident type", Toast.LENGTH_SHORT).show()
            return
        }

        if (currentLatitude == 0.0 && currentLongitude == 0.0) {
            Toast.makeText(this, "Waiting for location...", Toast.LENGTH_SHORT).show()
            return
        }

        // Get incident type name
        val incidentTypes = resources.getStringArray(R.array.fault_types)
        val incidentType = incidentTypes[faultTypeIndex]
        val description = editDescription.text.toString()

        // Generate reference ID
        val referenceId = Random.nextInt(10000, 99999)

        // Create fault report
        val faultReport = FaultReport(
            incidentType = incidentType,
            description = description,
            location = GeoPoint(currentLatitude, currentLongitude),
            address = currentAddress,
            status = "Reported",
            referenceId = referenceId
        )

        // Save to Firebase
        findViewById<View>(R.id.btnSubmit).isEnabled = false
        firestore.collection("fault_reports")
            .add(faultReport)
            .addOnSuccessListener {
                showSuccessDialog(referenceId)
            }
            .addOnFailureListener { e ->
                findViewById<View>(R.id.btnSubmit).isEnabled = true
                Toast.makeText(this, "Failed to submit: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun showSuccessDialog(referenceId: Int) {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_success)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.setCancelable(false)

        val referenceText = dialog.findViewById<TextView>(R.id.referenceId)
        referenceText.text = getString(R.string.reference_id_format, referenceId)

        dialog.findViewById<Button>(R.id.btnDone).setOnClickListener {
            dialog.dismiss()
            finish()
        }

        dialog.findViewById<Button>(R.id.btnViewStatus).setOnClickListener {
            dialog.dismiss()
            // TODO: Navigate to status screen
            Toast.makeText(this, "View Status - Coming soon", Toast.LENGTH_SHORT).show()
            finish()
        }

        dialog.show()
    }
}
