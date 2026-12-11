package com.example.falldetectionapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LocationActivity : AppCompatActivity(), LocationListener {

    private lateinit var llLocationPermissionCard: LinearLayout
    private lateinit var llGpsHardwareCard: LinearLayout
    private lateinit var llCoordinatesCard: LinearLayout

    private lateinit var tvLocationPermissionTitle: TextView
    private lateinit var tvLocationPermissionStatus: TextView
    private lateinit var tvGpsProviderStatus: TextView
    private lateinit var tvLatitude: TextView
    private lateinit var tvLongitude: TextView
    private lateinit var tvAccuracy: TextView
    private lateinit var tvLastLocationTime: TextView
    private lateinit var tvMapsPreview: TextView

    private lateinit var btnRequestLocationPermission: Button

    private lateinit var locationManager: LocationManager

    private val requestLocationPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            Toast.makeText(this, "Permisiune acordată pentru locație!", Toast.LENGTH_SHORT).show()
            updateLocationUI()
            startLocationUpdates()
        } else {
            Toast.makeText(
                this,
                "Permisiune refuzată. Activează locația din setări.",
                Toast.LENGTH_LONG
            ).show()
            updateLocationUI()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_location)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.locationRoot)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        llLocationPermissionCard = findViewById(R.id.llLocationPermissionCard)
        llGpsHardwareCard = findViewById(R.id.llGpsHardwareCard)
        llCoordinatesCard = findViewById(R.id.llCoordinatesCard)

        tvLocationPermissionTitle = findViewById(R.id.tvLocationPermissionTitle)
        tvLocationPermissionStatus = findViewById(R.id.tvLocationPermissionStatus)
        tvGpsProviderStatus = findViewById(R.id.tvGpsProviderStatus)
        tvLatitude = findViewById(R.id.tvLatitude)
        tvLongitude = findViewById(R.id.tvLongitude)
        tvAccuracy = findViewById(R.id.tvAccuracy)
        tvLastLocationTime = findViewById(R.id.tvLastLocationTime)
        tvMapsPreview = findViewById(R.id.tvMapsPreview)

        btnRequestLocationPermission = findViewById(R.id.btnRequestLocationPermission)
        val btnRefreshLocation = findViewById<Button>(R.id.btnRefreshLocation)
        val btnOpenLocationSettings = findViewById<Button>(R.id.btnOpenLocationSettings)
        val btnBackFromLocation = findViewById<Button>(R.id.btnBackFromLocation)

        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        styleCard(llGpsHardwareCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))
        styleCard(llCoordinatesCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))

        btnRequestLocationPermission.setOnClickListener {
            requestLocationPermission()
        }

        btnRefreshLocation.setOnClickListener {
            if (hasLocationPermission()) {
                startLocationUpdates()
                Toast.makeText(this, "Se actualizează coordonatele GPS...", Toast.LENGTH_SHORT).show()
            } else {
                requestLocationPermission()
            }
        }

        btnOpenLocationSettings.setOnClickListener {
            if (!isGpsEnabled()) {
                startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            } else {
                val intent = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", packageName, null)
                )
                startActivity(intent)
            }
        }

        btnBackFromLocation.setOnClickListener {
            finish()
        }

        loadSavedLocationPreview()
        updateLocationUI()
    }

    override fun onResume() {
        super.onResume()
        updateLocationUI()
        if (hasLocationPermission()) {
            startLocationUpdates()
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            locationManager.removeUpdates(this)
        } catch (e: Exception) {
            // Ignoram daca nu erau inregistrate actualizari active
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    private fun isGpsEnabled(): Boolean {
        return try {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        } catch (e: Exception) {
            false
        }
    }

    private fun requestLocationPermission() {
        if (hasLocationPermission()) {
            Toast.makeText(this, "Permisiunea de locație este deja acordată.", Toast.LENGTH_SHORT).show()
            startLocationUpdates()
        } else {
            requestLocationPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (!hasLocationPermission()) return

        try {
            val lastGps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val lastNetwork = if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            } else {
                null
            }

            val initialLocation = lastGps ?: lastNetwork
            if (initialLocation != null) {
                displayAndSaveLocation(initialLocation)
            }

            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    1f,
                    this
                )
            }

            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    2000L,
                    1f,
                    this
                )
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Nu s-a putut inițializa GPS-ul.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onLocationChanged(location: Location) {
        displayAndSaveLocation(location)
    }

    override fun onProviderEnabled(provider: String) {
        updateLocationUI()
    }

    override fun onProviderDisabled(provider: String) {
        updateLocationUI()
    }

    private fun displayAndSaveLocation(location: Location) {
        val lat = location.latitude
        val lon = location.longitude
        val accuracy = location.accuracy
        val timeFormatted = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())

        val latStr = String.format(Locale.US, "%.6f", lat)
        val lonStr = String.format(Locale.US, "%.6f", lon)
        val mapsLink = "https://maps.google.com/?q=$latStr,$lonStr"

        tvLatitude.text = "Latitudine: $latStr°"
        tvLongitude.text = "Longitudine: $lonStr°"
        tvAccuracy.text = String.format(Locale.US, "Acuratețe: ±%.1f m", accuracy)
        tvLastLocationTime.text = "Ultima actualizare: $timeFormatted"
        tvMapsPreview.text = "Link hartă: $mapsLink"

        val locationPrefs = getSharedPreferences("SafeStepLocation", MODE_PRIVATE)
        locationPrefs.edit()
            .putString("last_lat", latStr)
            .putString("last_lon", lonStr)
            .putString("last_location_time", timeFormatted)
            .putString("last_maps_link", mapsLink)
            .apply()
    }

    private fun loadSavedLocationPreview() {
        val locationPrefs = getSharedPreferences("SafeStepLocation", MODE_PRIVATE)
        val savedLat = locationPrefs.getString("last_lat", null)
        val savedLon = locationPrefs.getString("last_lon", null)
        val savedTime = locationPrefs.getString("last_location_time", null)
        val savedLink = locationPrefs.getString("last_maps_link", null)

        if (savedLat != null && savedLon != null) {
            tvLatitude.text = "Latitudine: $savedLat°"
            tvLongitude.text = "Longitudine: $savedLon°"
            tvLastLocationTime.text = "Ultima actualizare: ${savedTime ?: "-"}"
            tvMapsPreview.text = "Link hartă: ${savedLink ?: "-"}"
        }
    }

    private fun updateLocationUI() {
        if (hasLocationPermission()) {
            tvLocationPermissionTitle.text = "Permisiune acordată"
            tvLocationPermissionTitle.setTextColor(Color.parseColor("#2E7D32"))
            tvLocationPermissionStatus.text = "Aplicația poate accesa coordonatele GPS pentru alertele de urgență."
            styleCard(llLocationPermissionCard, Color.parseColor("#E6F4EA"), Color.parseColor("#2E7D32"))
            btnRequestLocationPermission.isEnabled = false
            btnRequestLocationPermission.text = "Permisiune activă"
            btnRequestLocationPermission.setTextColor(Color.WHITE)
            btnRequestLocationPermission.alpha = 0.7f
        } else {
            tvLocationPermissionTitle.text = "Permisiune necesară"
            tvLocationPermissionTitle.setTextColor(Color.parseColor("#C77700"))
            tvLocationPermissionStatus.text = "Apasă butonul de mai jos pentru a permite accesul la locația GPS."
            styleCard(llLocationPermissionCard, Color.parseColor("#FFF4E5"), Color.parseColor("#C77700"))
            btnRequestLocationPermission.isEnabled = true
            btnRequestLocationPermission.text = "Acordă permisiunea"
            btnRequestLocationPermission.setTextColor(Color.WHITE)
            btnRequestLocationPermission.alpha = 1.0f
        }

        if (isGpsEnabled()) {
            tvGpsProviderStatus.text = "GPS dispozitiv: Activ (pregătit pentru localizare)"
            tvGpsProviderStatus.setTextColor(Color.parseColor("#2E7D32"))
        } else {
            tvGpsProviderStatus.text = "GPS dispozitiv: Dezactivat (activează-l din setări)"
            tvGpsProviderStatus.setTextColor(Color.parseColor("#C62828"))
        }
    }

    private fun styleCard(card: LinearLayout, bgColor: Int, borderColor: Int) {
        card.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = (16 * resources.displayMetrics.density)
            setColor(bgColor)
            setStroke((2 * resources.displayMetrics.density).toInt(), borderColor)
        }
    }
}