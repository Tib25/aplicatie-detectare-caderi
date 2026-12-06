package com.example.falldetectionapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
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
import java.util.Locale
import kotlin.math.sqrt

class SensorsActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var llPermissionCard: LinearLayout
    private lateinit var llHardwareCard: LinearLayout
    private lateinit var llAccelerometerCard: LinearLayout
    private lateinit var tvPermissionTitle: TextView
    private lateinit var tvPermissionStatus: TextView
    private lateinit var tvAccelerometerAvailability: TextView
    private lateinit var tvGyroscopeAvailability: TextView
    private lateinit var tvAccX: TextView
    private lateinit var tvAccY: TextView
    private lateinit var tvAccZ: TextView
    private lateinit var tvAccMagnitude: TextView
    private lateinit var btnRequestPermission: Button

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Toast.makeText(this, "Permisiune acordată pentru senzori!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(
                this,
                "Permisiune refuzată. O poți activa oricând din Setări aplicație.",
                Toast.LENGTH_LONG
            ).show()
        }
        updatePermissionUI()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_sensors)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.sensorsRoot)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        llPermissionCard = findViewById(R.id.llPermissionCard)
        llHardwareCard = findViewById(R.id.llHardwareCard)
        llAccelerometerCard = findViewById(R.id.llAccelerometerCard)
        tvPermissionTitle = findViewById(R.id.tvPermissionTitle)
        tvPermissionStatus = findViewById(R.id.tvPermissionStatus)
        tvAccelerometerAvailability = findViewById(R.id.tvAccelerometerAvailability)
        tvGyroscopeAvailability = findViewById(R.id.tvGyroscopeAvailability)
        tvAccX = findViewById(R.id.tvAccX)
        tvAccY = findViewById(R.id.tvAccY)
        tvAccZ = findViewById(R.id.tvAccZ)
        tvAccMagnitude = findViewById(R.id.tvAccMagnitude)
        btnRequestPermission = findViewById(R.id.btnRequestPermission)

        val btnOpenAppSettings = findViewById<Button>(R.id.btnOpenAppSettings)
        val btnBack = findViewById<Button>(R.id.btnBackFromSensors)

        btnRequestPermission.setOnClickListener {
            requestSensorPermission()
        }

        btnOpenAppSettings.setOnClickListener {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)
            )
            startActivity(intent)
        }

        btnBack.setOnClickListener {
            finish()
        }

        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        styleCard(llHardwareCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))
        styleCard(llAccelerometerCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))

        checkHardwareSensors()
        updatePermissionUI()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionUI()

        // Porneste citirea datelor de la accelerometru cand ecranul este activ
        accelerometer?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        } ?: run {
            tvAccX.text = "Accelerometru indisponibil"
            tvAccY.text = "-"
            tvAccZ.text = "-"
            tvAccMagnitude.text = "Magnitudine totală: -"
        }
    }

    override fun onPause() {
        super.onPause()
        // Opreste citirea senzorilor cand utilizatorul paraseste ecranul
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val x = event.values[0]
            val y = event.values[1]
            val z = event.values[2]
            val magnitude = sqrt(x * x + y * y + z * z)

            tvAccX.text = String.format(Locale.US, "Axa X: %.2f m/s²", x)
            tvAccY.text = String.format(Locale.US, "Axa Y: %.2f m/s²", y)
            tvAccZ.text = String.format(Locale.US, "Axa Z: %.2f m/s²", z)
            tvAccMagnitude.text = String.format(Locale.US, "Magnitudine totală: %.2f m/s²", magnitude)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Nu este necesara tratarea schimbarilor de precizie in aceasta etapa
    }

    private fun checkHardwareSensors() {
        val hasAccelerometer = accelerometer != null
        val hasGyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null

        tvAccelerometerAvailability.text = if (hasAccelerometer) {
            "Accelerometru: Disponibil"
        } else {
            "Accelerometru: Indisponibil pe acest dispozitiv"
        }

        tvGyroscopeAvailability.text = if (hasGyroscope) {
            "Giroscop: Disponibil"
        } else {
            "Giroscop: Indisponibil pe acest dispozitiv"
        }
    }

    private fun hasSensorPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestSensorPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (hasSensorPermission()) {
                Toast.makeText(this, "Permisiunea este deja acordată.", Toast.LENGTH_SHORT).show()
            } else {
                requestPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            }
        } else {
            Toast.makeText(
                this,
                "Permisiunea este acordată automat pe această versiune de Android.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun updatePermissionUI() {
        if (hasSensorPermission()) {
            tvPermissionTitle.text = "Permisiune acordată"
            tvPermissionTitle.setTextColor(Color.parseColor("#2E7D32"))
            tvPermissionStatus.text = "Aplicația are acces la recunoașterea mișcării și poate monitoriza senzorii."
            styleCard(llPermissionCard, Color.parseColor("#E6F4EA"), Color.parseColor("#2E7D32"))
            btnRequestPermission.isEnabled = false
            btnRequestPermission.text = "Permisiune activă"
        } else {
            tvPermissionTitle.text = "Permisiune necesară"
            tvPermissionTitle.setTextColor(Color.parseColor("#C77700"))
            tvPermissionStatus.text = "Apasă butonul de mai jos pentru a permite accesul la senzorii de mișcare."
            styleCard(llPermissionCard, Color.parseColor("#FFF4E5"), Color.parseColor("#C77700"))
            btnRequestPermission.isEnabled = true
            btnRequestPermission.text = "Acordă permisiunea"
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