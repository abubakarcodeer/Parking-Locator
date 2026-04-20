package com.example.parkinglocator

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.*
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.common.api.ResolvableApiException
import com.google.android.gms.location.*
import kotlinx.coroutines.*
import org.json.JSONObject
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/**
 * MainActivity: The core screen of the Parking Locator app.
 * Handles map visualization, user location tracking, and parking spot searching.
 */
class MainActivity : AppCompatActivity() {
    private lateinit var map: MapView
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var etSearch: EditText
    private lateinit var spinnerType: Spinner
    private lateinit var btnSearch: Button

    // Handles the result of the system dialog to enable GPS/Location settings.
    private val locationSettingsLauncher =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
            if (it.resultCode == RESULT_OK) startLocationUpdates()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Load OpenStreetMap configuration
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", MODE_PRIVATE))

        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }
        setupEdgeToEdge()
        // Initialize UI components
        etSearch = findViewById(R.id.et_location_search)
        spinnerType = findViewById(R.id.spinner_machine_type)
        btnSearch = findViewById(R.id.btn_search)
        map = findViewById(R.id.map)

        setupMap()
        setupSpinner()

        // Initialize location services
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        checkPermissions()

        // Search button logic: Decide whether to search by address or current location
        btnSearch.setOnClickListener {
            val query = etSearch.text.toString()
            val type = spinnerType.selectedItem.toString()
            setLoading(true)
            if (query.isNotEmpty()) {
                searchLocation(query, type) // Search by address string
            } else {
                // Search near current user location
                getCurrentLocation { fetchParking(GeoPoint(it.latitude, it.longitude), type) }
            }
        }
    }

    /**
     * Configures the window to be fully transparent for a glassmorphism effect.
     */
    private fun setupEdgeToEdge() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightNavigationBars = false
            isAppearanceLightStatusBars = false
        }
    }

    /**
     * Initializes the MapView with default zoom and touch controls.
     */
    private fun setupMap() = map.apply {
        setTileSource(TileSourceFactory.MAPNIK)
        setMultiTouchControls(true)
        controller.setZoom(15.0)
    }

    /**
     * Sets up the vehicle type selector with custom icons and labels.
     */
    private fun setupSpinner() {
        val types = arrayOf("Car", "Bike", "Rikshaw", "SUV")
        val icons =
            arrayOf(R.drawable.ic_car, R.drawable.ic_bike, R.drawable.ic_rikshaw, R.drawable.ic_suv)
        spinnerType.adapter = VehicleTypeAdapter(this, types, icons)
    }

    /**
     * Updates the Search button text and state during network operations.
     */
    private fun setLoading(isLoading: Boolean) {
        btnSearch.isEnabled = !isLoading
        btnSearch.text = if (isLoading) "Searching..." else "Search Parking"
    }

    /**
     * Ensures the app has the necessary location permissions.
     */
    private fun checkPermissions() {
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1
            )
        } else checkSettings()
    }

    /**
     * Verifies if GPS is enabled on the device; prompts the user if not.
     */
    private fun checkSettings() {
        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000).build()
        LocationServices.getSettingsClient(this).checkLocationSettings(
            LocationSettingsRequest.Builder().addLocationRequest(req).build()
        ).addOnSuccessListener { startLocationUpdates() }.addOnFailureListener {
                if (it is ResolvableApiException) try {
                    locationSettingsLauncher.launch(it.resolution.let { res ->
                        androidx.activity.result.IntentSenderRequest.Builder(res).build()
                    })
                } catch (e: Exception) { /* Ignore */ }
            }
    }

    /**
     * Starts tracking the user and adds a marker at their current position.
     */
    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        getCurrentLocation { location ->
            val point = GeoPoint(location.latitude, location.longitude)
            map.controller.setCenter(point)
            addMarker(point, "You are here", R.drawable.ic_location, R.color.accentNeon)
            reverseGeocode(location.latitude, location.longitude) // Show address in EditText
        }
    }

    /**
     * Retrieves the most accurate current location of the device.
     */
    @SuppressLint("MissingPermission")
    private fun getCurrentLocation(onLocation: (android.location.Location) -> Unit) {
        fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
            if (loc != null) onLocation(loc) else {
                val req =
                    LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1000).setMaxUpdates(1)
                        .build()
                fusedLocationClient.requestLocationUpdates(req, object : LocationCallback() {
                    override fun onLocationResult(res: LocationResult) {
                        res.lastLocation?.let(onLocation)
                    }
                }, mainLooper)
            }
        }
    }

    /**
     * Reusable helper to add a customized marker to the MapView.
     */
    private fun addMarker(
        point: GeoPoint, title: String, iconRes: Int, tintRes: Int? = null, snippet: String? = null
    ) {
        Marker(map).apply {
            position = point
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            this.title = title
            this.snippet = snippet
            icon = ContextCompat.getDrawable(this@MainActivity, iconRes)?.apply {
                tintRes?.let { setTint(ContextCompat.getColor(this@MainActivity, it)) }
            }
            map.overlays.add(this)
        }
    }

    /**
     * Converts latitude/longitude to a readable street address (reverse geocoding).
     */
    private fun reverseGeocode(lat: Double, lon: Double) {
        val geocoder = Geocoder(this, Locale.getDefault())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(lat, lon, 1) {
                it.firstOrNull()?.let { addr ->
                    runOnUiThread { etSearch.setText(addr.getAddressLine(0)) }
                }
            }
        } else lifecycleScope.launch(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION") geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()?.let { addr ->
                    withContext(Dispatchers.Main) { etSearch.setText(addr.getAddressLine(0)) }
                }
            } catch (e: Exception) { /* Handle error if needed */ }
        }
    }

    /**
     * Finds coordinates for a search string and then looks for nearby parking.
     */
    private fun searchLocation(name: String, type: String) {
        val geocoder = Geocoder(this, Locale.getDefault())
        val onResult: (GeoPoint?) -> Unit = { point ->
            lifecycleScope.launch(Dispatchers.Main) {
                if (point != null) {
                    map.controller.animateTo(point)
                    fetchParking(point, type)
                } else {
                    setLoading(false)
                    Toast.makeText(this@MainActivity, "Location not found", Toast.LENGTH_SHORT).show()
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocationName(name, 1) {
                onResult(it.firstOrNull()?.let { a -> GeoPoint(a.latitude, a.longitude) })
            }
        } else lifecycleScope.launch(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION") val point = geocoder.getFromLocationName(name, 1)?.firstOrNull()
                        ?.let { a -> GeoPoint(a.latitude, a.longitude) }
                onResult(point)
            } catch (e: Exception) { onResult(null) }
        }
    }

    /**
     * Communicates with Overpass API to fetch parking locations within a 5km radius.
     */
    private fun fetchParking(center: GeoPoint, type: String) {
        val queryType = if (type == "Bike") "bicycle_parking" else "parking"
        val query = "[out:json];node[\"amenity\"=\"$queryType\"](around:5000,${center.latitude},${center.longitude});out;"
        val url = "https://overpass-api.de/api/interpreter?data=${URLEncoder.encode(query, "UTF-8")}"

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    setRequestProperty("User-Agent", "ParkingLocator/1.0")
                    connectTimeout = 15000
                }
                if (conn.responseCode == 200) {
                    val elements = JSONObject(conn.inputStream.bufferedReader().use { it.readText() }).getJSONArray("elements")
                    withContext(Dispatchers.Main) {
                        map.overlays.clear()
                        // Re-add center marker
                        addMarker(center, "Search Center", R.drawable.ic_location, R.color.accentNeon)

                        // Add markers for all found parking spots
                        for (i in 0 until elements.length()) {
                            val el = elements.getJSONObject(i)
                            val icon = when (type) {
                                "Car" -> R.drawable.ic_car
                                "Bike" -> R.drawable.ic_bike
                                "Rikshaw" -> R.drawable.ic_rikshaw
                                "SUV" -> R.drawable.ic_suv
                                else -> R.drawable.ic_car
                            }
                            addMarker(
                                GeoPoint(el.getDouble("lat"), el.getDouble("lon")),
                                el.optJSONObject("tags")?.optString("name") ?: "Parking Spot",
                                icon,
                                R.color.accentNeon,
                                "Type: $type"
                            )
                        }
                        map.invalidate() // Refresh map
                        Toast.makeText(this@MainActivity, "Found ${elements.length()} spots", Toast.LENGTH_SHORT).show()
                    }
                } else withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Server error", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                withContext(Dispatchers.Main) { setLoading(false) }
            }
        }
    }

    override fun onResume() { super.onResume(); map.onResume() }
    override fun onPause() { super.onPause(); map.onPause() }

    override fun onRequestPermissionsResult(req: Int, p: Array<out String>, res: IntArray) {
        super.onRequestPermissionsResult(req, p, res)
        if (req == 1 && res.isNotEmpty() && res[0] == PackageManager.PERMISSION_GRANTED) checkSettings()
    }
}
