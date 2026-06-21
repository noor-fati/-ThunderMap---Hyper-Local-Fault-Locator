package com.noor.thundermap

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.MapView
import com.mapbox.maps.Style
import com.mapbox.maps.plugin.PuckBearing
import com.mapbox.maps.plugin.annotation.annotations
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationManager
import com.mapbox.maps.plugin.annotation.generated.PointAnnotationOptions
import com.mapbox.maps.plugin.annotation.generated.createPointAnnotationManager
import com.mapbox.maps.plugin.gestures.addOnMapClickListener
import com.mapbox.maps.plugin.locationcomponent.OnIndicatorPositionChangedListener
import com.mapbox.maps.plugin.locationcomponent.location
import com.noor.thundermap.model.FaultReport
import android.graphics.Bitmap
import android.graphics.Canvas
import android.text.Editable
import android.text.TextWatcher
import android.view.inputmethod.EditorInfo
import androidx.core.content.res.ResourcesCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class MapActivity : AppCompatActivity() {

    private lateinit var mapView: MapView
    private lateinit var bottomSheet: LinearLayout
    private lateinit var firestore: FirebaseFirestore
    private var selectedFilter = "all"
    private var faultReports = mutableListOf<FaultReport>()
    private var pointAnnotationManager: PointAnnotationManager? = null
    private lateinit var faultCard: LinearLayout
    private var selectedFault: FaultReport? = null
    private var searchQuery = ""
    private lateinit var searchInput: EditText

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            showUserLocation()
        } else {
            Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    private val onIndicatorPositionChangedListener = object : OnIndicatorPositionChangedListener {
        override fun onIndicatorPositionChanged(point: Point) {
            mapView.mapboxMap.setCamera(
                CameraOptions.Builder()
                    .center(point)
                    .zoom(14.0)
                    .build()
            )
            mapView.location.removeOnIndicatorPositionChangedListener(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        mapView = findViewById(R.id.mapView)
        bottomSheet = findViewById(R.id.bottomSheet)
        faultCard = findViewById(R.id.faultCard)
        firestore = FirebaseFirestore.getInstance()

        // Hide bottom sheet by default (only show when marker clicked)
        bottomSheet.visibility = View.GONE

        setupMap()
        setupClickListeners()
        setupFilterChips()
        loadFaultReports()
    }

    private fun setupMap() {
        mapView.mapboxMap.loadStyle(Style.DARK) {
            // Initialize annotation manager for markers
            pointAnnotationManager = mapView.annotations.createPointAnnotationManager()
            
            // Hide bottom sheet when clicking on map (outside markers)
            mapView.mapboxMap.addOnMapClickListener {
                hideBottomSheet()
                true
            }
            
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                showUserLocation()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    private fun hideBottomSheet() {
        bottomSheet.visibility = View.GONE
    }

    private fun showBottomSheet() {
        bottomSheet.visibility = View.VISIBLE
    }

    private fun showUserLocation() {
        mapView.location.updateSettings {
            enabled = true
            puckBearingEnabled = true
            puckBearing = PuckBearing.COURSE
        }
        mapView.location.addOnIndicatorPositionChangedListener(onIndicatorPositionChangedListener)
    }

    private fun setupClickListeners() {
        findViewById<ImageView>(R.id.btnMyLocation).setOnClickListener {
            centerOnUserLocation()
        }

        findViewById<ImageView>(R.id.btnLayers).setOnClickListener {
            Toast.makeText(this, "Map layers - Coming soon", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnReportFault).setOnClickListener {
            startActivity(Intent(this, ReportFaultActivity::class.java))
        }

        findViewById<Button>(R.id.btnConfirm).setOnClickListener {
            Toast.makeText(this, "Confirmed! Thank you for verifying.", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnViewDetails).setOnClickListener {
            selectedFault?.let { fault ->
                val intent = Intent(this, FaultDetailsActivity::class.java).apply {
                    putExtra(FaultDetailsActivity.EXTRA_FAULT_ID, fault.id)
                    putExtra(FaultDetailsActivity.EXTRA_INCIDENT_TYPE, fault.incidentType)
                    putExtra(FaultDetailsActivity.EXTRA_DESCRIPTION, fault.description)
                    putExtra(FaultDetailsActivity.EXTRA_ADDRESS, fault.address)
                    putExtra(FaultDetailsActivity.EXTRA_STATUS, fault.status)
                    putExtra(FaultDetailsActivity.EXTRA_REFERENCE_ID, fault.referenceId)
                    putExtra(FaultDetailsActivity.EXTRA_LATITUDE, fault.location.latitude)
                    putExtra(FaultDetailsActivity.EXTRA_LONGITUDE, fault.location.longitude)
                    fault.reportedAt?.let { timestamp ->
                        putExtra(FaultDetailsActivity.EXTRA_REPORTED_AT, timestamp.toDate().time)
                    }
                }
                startActivity(intent)
            }
        }

        findViewById<ImageView>(R.id.btnMic).setOnClickListener {
            Toast.makeText(this, "Voice search - Coming soon", Toast.LENGTH_SHORT).show()
        }

        // Setup search functionality
        searchInput = findViewById(R.id.searchInput)
        searchInput.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch(v.text.toString())
                true
            } else {
                false
            }
        }

        // Real-time search as user types
        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                searchQuery = s?.toString()?.trim() ?: ""
                displayFaultMarkers()
            }
        })
    }

    private fun performSearch(query: String) {
        searchQuery = query.trim()
        
        if (searchQuery.isEmpty()) {
            displayFaultMarkers()
            return
        }

        // Check if searching by ID (e.g., "#ID-78909" or "78909")
        val idSearch = searchQuery.replace("#", "").replace("ID-", "").replace("id-", "")
        val searchById = idSearch.toIntOrNull()

        if (searchById != null) {
            // Search by reference ID
            val foundFault = faultReports.find { it.referenceId == searchById }
            if (foundFault != null) {
                displayLatestFault(foundFault)
                // Center map on the found fault
                mapView.mapboxMap.setCamera(
                    CameraOptions.Builder()
                        .center(Point.fromLngLat(foundFault.location.longitude, foundFault.location.latitude))
                        .zoom(16.0)
                        .build()
                )
                Toast.makeText(this, "Found: ${foundFault.incidentType}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "No fault found with ID: $searchQuery", Toast.LENGTH_SHORT).show()
            }
        } else {
            // Search by address or incident type
            val foundFault = faultReports.find { 
                it.address.lowercase().contains(searchQuery.lowercase()) ||
                it.incidentType.lowercase().contains(searchQuery.lowercase()) ||
                it.description.lowercase().contains(searchQuery.lowercase())
            }
            
            if (foundFault != null) {
                displayLatestFault(foundFault)
                // Center map on the found fault
                mapView.mapboxMap.setCamera(
                    CameraOptions.Builder()
                        .center(Point.fromLngLat(foundFault.location.longitude, foundFault.location.latitude))
                        .zoom(16.0)
                        .build()
                )
                Toast.makeText(this, "Found: ${foundFault.incidentType}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "No faults found matching: $searchQuery", Toast.LENGTH_SHORT).show()
            }
        }
        
        displayFaultMarkers()
    }

    private fun setupFilterChips() {
        val chipAll = findViewById<TextView>(R.id.chipAll)
        val chipTransformer = findViewById<LinearLayout>(R.id.chipTransformer)
        val chipSparking = findViewById<LinearLayout>(R.id.chipSparking)
        val chipOutage = findViewById<LinearLayout>(R.id.chipOutage)
        val chipDowned = findViewById<LinearLayout>(R.id.chipDowned)

        chipAll.setOnClickListener { selectFilter("all") }
        chipTransformer.setOnClickListener { selectFilter("transformer") }
        chipSparking.setOnClickListener { selectFilter("sparking") }
        chipOutage.setOnClickListener { selectFilter("outage") }
        chipDowned.setOnClickListener { selectFilter("downed") }
    }

    private fun selectFilter(filter: String) {
        selectedFilter = filter

        val chipAll = findViewById<TextView>(R.id.chipAll)
        val chipTransformer = findViewById<LinearLayout>(R.id.chipTransformer)
        val chipSparking = findViewById<LinearLayout>(R.id.chipSparking)
        val chipOutage = findViewById<LinearLayout>(R.id.chipOutage)
        val chipDowned = findViewById<LinearLayout>(R.id.chipDowned)

        // Reset all chips
        chipAll.setBackgroundResource(R.drawable.bg_chip_inactive)
        chipAll.setTextColor(ContextCompat.getColor(this, android.R.color.white))
        chipTransformer.setBackgroundResource(R.drawable.bg_chip_inactive)
        chipSparking.setBackgroundResource(R.drawable.bg_chip_inactive)
        chipOutage.setBackgroundResource(R.drawable.bg_chip_inactive)
        chipDowned.setBackgroundResource(R.drawable.bg_chip_inactive)

        // Highlight selected
        when (filter) {
            "all" -> {
                chipAll.setBackgroundResource(R.drawable.bg_chip_active)
                chipAll.setTextColor(ContextCompat.getColor(this, R.color.location_error_bg))
            }
            "transformer" -> chipTransformer.setBackgroundResource(R.drawable.bg_chip_active)
            "sparking" -> chipSparking.setBackgroundResource(R.drawable.bg_chip_active)
            "outage" -> chipOutage.setBackgroundResource(R.drawable.bg_chip_active)
            "downed" -> chipDowned.setBackgroundResource(R.drawable.bg_chip_active)
        }

        // Apply filter to map markers
        displayFaultMarkers()
    }

    private fun centerOnUserLocation() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            mapView.location.addOnIndicatorPositionChangedListener(onIndicatorPositionChangedListener)
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    override fun onStart() {
        super.onStart()
        mapView.onStart()
    }

    override fun onStop() {
        super.onStop()
        mapView.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView.location.removeOnIndicatorPositionChangedListener(onIndicatorPositionChangedListener)
        mapView.onDestroy()
    }

    private fun loadFaultReports() {
        firestore.collection("fault_reports")
            .orderBy("reportedAt", Query.Direction.DESCENDING)
            .limit(50)
            .get()
            .addOnSuccessListener { documents ->
                faultReports.clear()
                for (document in documents) {
                    val report = document.toObject(FaultReport::class.java)
                    faultReports.add(report)
                }
                if (faultReports.isNotEmpty()) {
                    displayFaultMarkers()
                }
                // Keep fault card hidden until user clicks a marker
            }
            .addOnFailureListener {
                // Keep bottom sheet hidden if Firebase fails
                bottomSheet.visibility = View.GONE
            }
    }

    private fun displayFaultMarkers() {
        pointAnnotationManager?.let { manager ->
            // Clear existing markers
            manager.deleteAll()

            // Filter reports based on selected filter
            var filteredReports = when (selectedFilter) {
                "all" -> faultReports
                "transformer" -> faultReports.filter { it.incidentType.lowercase().contains("transformer") }
                "sparking" -> faultReports.filter { it.incidentType.lowercase().contains("spark") }
                "outage" -> faultReports.filter { it.incidentType.lowercase().contains("outage") }
                "downed" -> faultReports.filter { 
                    it.incidentType.lowercase().contains("fallen") || 
                    it.incidentType.lowercase().contains("downed") ||
                    it.incidentType.lowercase().contains("wire")
                }
                else -> faultReports
            }

            // Apply search filter if query exists
            if (searchQuery.isNotEmpty()) {
                val idSearch = searchQuery.replace("#", "").replace("ID-", "").replace("id-", "")
                val searchById = idSearch.toIntOrNull()
                
                filteredReports = if (searchById != null) {
                    filteredReports.filter { it.referenceId == searchById }
                } else {
                    filteredReports.filter {
                        it.address.lowercase().contains(searchQuery.lowercase()) ||
                        it.incidentType.lowercase().contains(searchQuery.lowercase()) ||
                        it.description.lowercase().contains(searchQuery.lowercase())
                    }
                }
            }

            // Add markers for each fault report with appropriate icon and address label
            filteredReports.forEach { fault ->
                val point = Point.fromLngLat(fault.location.longitude, fault.location.latitude)
                val markerDrawable = getMarkerDrawableForFaultType(fault.incidentType)
                val markerBitmap = getBitmapFromDrawable(markerDrawable)
                
                // Get short address for label (first part before comma)
                val shortAddress = fault.address.split(",").firstOrNull()?.trim() ?: ""
                
                val pointAnnotationOptions = PointAnnotationOptions()
                    .withPoint(point)
                    .withIconImage(markerBitmap)
                    .withIconSize(1.2)
                    .withTextField(shortAddress)
                    .withTextSize(11.0)
                    .withTextColor("#FFFFFF")
                    .withTextHaloColor("#06181F")
                    .withTextHaloWidth(1.5)
                    .withTextOffset(listOf(0.0, 2.0))
                manager.create(pointAnnotationOptions)
            }

            // Set click listener for markers
            manager.addClickListener { annotation ->
                val clickedPoint = annotation.point
                val clickedFault = faultReports.find { 
                    it.location.latitude == clickedPoint.latitude() && 
                    it.location.longitude == clickedPoint.longitude() 
                }
                clickedFault?.let { displayLatestFault(it) }
                true
            }
        }
    }

    private fun getMarkerDrawableForFaultType(incidentType: String): Int {
        val type = incidentType.lowercase()
        return when {
            type.contains("transformer") -> R.drawable.ic_marker_transformer
            type.contains("spark") -> R.drawable.ic_marker_sparking
            type.contains("outage") -> R.drawable.ic_marker_outage
            type.contains("fallen") || type.contains("downed") || type.contains("wire") -> R.drawable.ic_marker_downed
            else -> R.drawable.ic_marker_default
        }
    }

    private fun getBitmapFromDrawable(drawableId: Int): Bitmap {
        val drawable = ResourcesCompat.getDrawable(resources, drawableId, theme)!!
        val bitmap = Bitmap.createBitmap(
            drawable.intrinsicWidth,
            drawable.intrinsicHeight,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun displayLatestFault(fault: FaultReport) {
        selectedFault = fault
        showBottomSheet()
        findViewById<TextView>(R.id.faultTitle).text = fault.incidentType
        findViewById<TextView>(R.id.faultAddress).text = fault.address.ifEmpty { "Location not available" }
        findViewById<TextView>(R.id.faultDescription).text = fault.description.ifEmpty { "No additional details" }
        findViewById<TextView>(R.id.faultId).text = "#ID-${fault.referenceId}"
        
        // Calculate time ago
        fault.reportedAt?.let { timestamp ->
            val timeAgo = getTimeAgo(timestamp.toDate())
            findViewById<TextView>(R.id.faultTime).text = timeAgo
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

    override fun onResume() {
        super.onResume()
        loadFaultReports()
    }
}
