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
    private var lastAcceptedLocationTime: Long = 0L //retinem momentul ultimei locatii acceptate
    private val requestLocationPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            Toast.makeText(this, getString(R.string.toast_loc_perm_granted), Toast.LENGTH_SHORT).show()
            updateLocationUI()
            startLocationUpdates()
        } else {
            Toast.makeText(this, getString(R.string.toast_loc_perm_denied), Toast.LENGTH_LONG).show()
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
                Toast.makeText(this, getString(R.string.toast_loc_updating), Toast.LENGTH_SHORT).show()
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
            // Ignoram
        }
    }

    //verificam permisiunea pentru locatia precisa
    private fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    //verificam permisiunea pentru locatia aproximativa
    private fun hasCoarseLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    //verificam daca avem cel putin o permisiune de localizare
    private fun hasLocationPermission(): Boolean {
        return hasFineLocationPermission() || hasCoarseLocationPermission()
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
            Toast.makeText(this, getString(R.string.toast_loc_perm_already), Toast.LENGTH_SHORT).show()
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
            //accesam ultima locatie GPS doar daca avem permisiune pentru locatia precisa
            val lastGps = if (hasFineLocationPermission() && isGpsEnabled()) {
                locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            } else {
                null
            }
            val lastNetwork = if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            } else {
                null
            }

            val initialLocation = listOfNotNull(lastGps, lastNetwork).maxByOrNull { it.elapsedRealtimeNanos } //alegem cea mai recenta locatie disponibila.
            if (initialLocation != null) {
                displayAndSaveLocation(initialLocation)
            }

            //solicitam actualizari GPS doar daca avem permisiune pentru locatia precisa
            if (hasFineLocationPermission() && isGpsEnabled()) {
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
            Toast.makeText(this, getString(R.string.toast_loc_init_error), Toast.LENGTH_SHORT).show()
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
        if (!hasLocationPermission()) return //verificam daca mai avem permisiune pentru localizare
        if (location.elapsedRealtimeNanos < lastAcceptedLocationTime) return //ignoram locatiile mai vechi decat ultima locatie acceptata.
        lastAcceptedLocationTime = location.elapsedRealtimeNanos
        val lat = location.latitude
        val lon = location.longitude
        val accuracy = location.accuracy
        //folosim momentul real in care a fost obtinuta locatia
        val timeFormatted = SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault())
            .format(Date(location.time))

        val latStr = String.format(Locale.US, "%.6f", lat)
        val lonStr = String.format(Locale.US, "%.6f", lon)
        val mapsLink = "https://maps.google.com/?q=$latStr,$lonStr"

        tvLatitude.text = getString(R.string.location_lat_fmt, latStr)
        tvLongitude.text = getString(R.string.location_lon_fmt, lonStr)
        tvAccuracy.text = if (location.hasAccuracy()) { //afisam precizia doar daca aceasta este disponibila
            getString(R.string.location_acc_fmt, accuracy)
        } else {
            "—"
        }
        tvLastLocationTime.text = getString(R.string.location_time_fmt, timeFormatted)
        tvMapsPreview.text = getString(R.string.location_maps_fmt, mapsLink)

        val locationPrefs = getSharedPreferences("SafeStepLocation", MODE_PRIVATE)
        locationPrefs.edit()
            .putString("last_lat", latStr)
            .putString("last_lon", lonStr)
            .putString("last_location_time", timeFormatted)
            .putLong("last_location_timestamp", location.time)
            .putString("last_maps_link", mapsLink)
            .putBoolean("last_location_precise", hasFineLocationPermission())
            .putFloat("last_location_accuracy", if (location.hasAccuracy()) accuracy else -1f)
            .apply()
    }

    private fun loadSavedLocationPreview() {
        if (!hasLocationPermission()) return //nu afisam locatia salvata daca nu avem permisiune
        val locationPrefs = getSharedPreferences("SafeStepLocation", MODE_PRIVATE)
        val savedLocationPrecise = locationPrefs.getBoolean("last_location_precise", true)  //verificam tipul permisiunii cu care a fost salvata locatia
        if (savedLocationPrecise && !hasFineLocationPermission()) return //nu afisam coordonate precise daca avem doar permisiune aproximativa
        val savedLat = locationPrefs.getString("last_lat", null)
        val savedLon = locationPrefs.getString("last_lon", null)
        val savedTime = locationPrefs.getString("last_location_time", null)
        val savedLink = locationPrefs.getString("last_maps_link", null)
        val savedAccuracy = locationPrefs.getFloat("last_location_accuracy", -1f)

        if (savedLat != null && savedLon != null) {
            tvLatitude.text = getString(R.string.location_lat_fmt, savedLat)
            tvLongitude.text = getString(R.string.location_lon_fmt, savedLon)
            tvAccuracy.text = if (savedAccuracy >= 0f) {
                getString(R.string.location_acc_fmt, savedAccuracy)
            } else {
                "—"
            }
            tvLastLocationTime.text = getString(R.string.location_time_fmt, savedTime ?: "-")
            tvMapsPreview.text = getString(R.string.location_maps_fmt, savedLink ?: "-")
        }
    }

    private fun updateLocationUI() {
        //actualizam aspectul cardului in functie de permisiunea acordata
        when {
            hasFineLocationPermission() -> {
                tvLocationPermissionTitle.text =
                    getString(R.string.location_perm_precise_title)
                tvLocationPermissionTitle.setTextColor(Color.parseColor("#2E7D32"))

                tvLocationPermissionStatus.text =
                    getString(R.string.location_perm_granted_msg)

                styleCard(llLocationPermissionCard,
                    Color.parseColor("#E6F4EA"),
                    Color.parseColor("#2E7D32"))
            }

            hasCoarseLocationPermission() -> {
                tvLocationPermissionTitle.text =
                    getString(R.string.location_perm_approximate_title)
                tvLocationPermissionTitle.setTextColor(Color.parseColor("#C77700"))

                tvLocationPermissionStatus.text =
                    getString(R.string.location_perm_approximate_msg)

                styleCard(llLocationPermissionCard,
                    Color.parseColor("#FFF4E5"),
                    Color.parseColor("#C77700"))
            }

            else -> {
                tvLocationPermissionTitle.text =
                    getString(R.string.location_perm_needed_title)
                tvLocationPermissionTitle.setTextColor(Color.parseColor("#C62828"))

                tvLocationPermissionStatus.text =
                    getString(R.string.location_perm_needed_msg)

                styleCard(llLocationPermissionCard,
                    Color.parseColor("#FDECEC"),
                    Color.parseColor("#C62828"))
            }
        }

        //actualizam butonul pentru acordarea permisiunii
        val permissionGranted = hasLocationPermission()
        //ascundem coordonatele afisate daca permisiunea a fost retrasa
        val locationPrefs = getSharedPreferences("SafeStepLocation", MODE_PRIVATE)
        val savedLocationPrecise = locationPrefs.getBoolean("last_location_precise", true)
        //ascundem coordonatele daca permisiunea actuala nu permite afisarea lor
        if (!permissionGranted || (savedLocationPrecise && !hasFineLocationPermission())) {
            tvLatitude.text = getString(R.string.location_lat_fmt, "-")
            tvLongitude.text = getString(R.string.location_lon_fmt, "-")
            tvAccuracy.text = "—"
            tvLastLocationTime.text = getString(R.string.location_time_fmt, "-")
            tvMapsPreview.text = getString(R.string.location_maps_fmt, "-")
        }

        btnRequestLocationPermission.isEnabled = !permissionGranted
        btnRequestLocationPermission.text = getString(
            if (permissionGranted) R.string.btn_permission_active
            else R.string.btn_grant_permission
        )
        btnRequestLocationPermission.setTextColor(Color.WHITE)
        btnRequestLocationPermission.alpha =
            if (permissionGranted) 0.7f else 1.0f

        //actualizam starea serviciului GPS
        if (isGpsEnabled()) {
            tvGpsProviderStatus.text = getString(R.string.location_gps_enabled)
            tvGpsProviderStatus.setTextColor(Color.parseColor("#2E7D32"))
        } else {
            tvGpsProviderStatus.text = getString(R.string.location_gps_disabled)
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