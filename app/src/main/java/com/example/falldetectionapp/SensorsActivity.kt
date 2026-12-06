package com.example.falldetectionapp

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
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

class SensorsActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var llPermissionCard: LinearLayout
    private lateinit var llDetectionCard: LinearLayout
    private lateinit var llHardwareCard: LinearLayout
    private lateinit var llAccelerometerCard: LinearLayout
    private lateinit var llGyroscopeCard: LinearLayout

    private lateinit var tvPermissionTitle: TextView
    private lateinit var tvPermissionStatus: TextView
    private lateinit var tvDetectionStatus: TextView
    private lateinit var tvCurrentThreshold: TextView
    private lateinit var tvSuddenMovementStatus: TextView
    private lateinit var tvOrientationChangeStatus: TextView
    private lateinit var tvAccelerometerAvailability: TextView
    private lateinit var tvGyroscopeAvailability: TextView
    private lateinit var tvAccX: TextView
    private lateinit var tvAccY: TextView
    private lateinit var tvAccZ: TextView
    private lateinit var tvAccMagnitude: TextView
    private lateinit var tvGyroX: TextView
    private lateinit var tvGyroY: TextView
    private lateinit var tvGyroZ: TextView
    private lateinit var tvGyroMagnitude: TextView

    private lateinit var btnThresholdLow: Button
    private lateinit var btnThresholdMedium: Button
    private lateinit var btnThresholdHigh: Button
    private lateinit var btnToggleDetection: Button
    private lateinit var btnRequestPermission: Button

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var gyroscope: Sensor? = null

    private lateinit var fallDetector: FallDetector
    private var isDetectionEnabled: Boolean = true
    private var isAlertLaunched: Boolean = false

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
        llDetectionCard = findViewById(R.id.llDetectionCard)
        llHardwareCard = findViewById(R.id.llHardwareCard)
        llAccelerometerCard = findViewById(R.id.llAccelerometerCard)
        llGyroscopeCard = findViewById(R.id.llGyroscopeCard)

        tvPermissionTitle = findViewById(R.id.tvPermissionTitle)
        tvPermissionStatus = findViewById(R.id.tvPermissionStatus)
        tvDetectionStatus = findViewById(R.id.tvDetectionStatus)
        tvCurrentThreshold = findViewById(R.id.tvCurrentThreshold)
        tvSuddenMovementStatus = findViewById(R.id.tvSuddenMovementStatus)
        tvOrientationChangeStatus = findViewById(R.id.tvOrientationChangeStatus)
        tvAccelerometerAvailability = findViewById(R.id.tvAccelerometerAvailability)
        tvGyroscopeAvailability = findViewById(R.id.tvGyroscopeAvailability)
        tvAccX = findViewById(R.id.tvAccX)
        tvAccY = findViewById(R.id.tvAccY)
        tvAccZ = findViewById(R.id.tvAccZ)
        tvAccMagnitude = findViewById(R.id.tvAccMagnitude)
        tvGyroX = findViewById(R.id.tvGyroX)
        tvGyroY = findViewById(R.id.tvGyroY)
        tvGyroZ = findViewById(R.id.tvGyroZ)
        tvGyroMagnitude = findViewById(R.id.tvGyroMagnitude)

        btnThresholdLow = findViewById(R.id.btnThresholdLow)
        btnThresholdMedium = findViewById(R.id.btnThresholdMedium)
        btnThresholdHigh = findViewById(R.id.btnThresholdHigh)
        btnToggleDetection = findViewById(R.id.btnToggleDetection)
        btnRequestPermission = findViewById(R.id.btnRequestPermission)

        val btnOpenAppSettings = findViewById<Button>(R.id.btnOpenAppSettings)
        val btnBack = findViewById<Button>(R.id.btnBackFromSensors)

        // Incarca pragul salvat anterior (sau implicit 18.0 m/s^2)
        val settingsPrefs = getSharedPreferences("SafeStepSettings", MODE_PRIVATE)
        val savedThreshold = settingsPrefs.getFloat("accel_threshold", FallDetector.DEFAULT_ACCEL_THRESHOLD)
        fallDetector = FallDetector(accelThreshold = savedThreshold)

        btnThresholdLow.setOnClickListener { updateAccelerationThreshold(FallDetector.THRESHOLD_LOW) }
        btnThresholdMedium.setOnClickListener { updateAccelerationThreshold(FallDetector.DEFAULT_ACCEL_THRESHOLD) }
        btnThresholdHigh.setOnClickListener { updateAccelerationThreshold(FallDetector.THRESHOLD_HIGH) }

        btnToggleDetection.setOnClickListener {
            isDetectionEnabled = !isDetectionEnabled
            fallDetector.reset()
            updateDetectionControlsUI()
        }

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
        gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        styleCard(llDetectionCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))
        styleCard(llHardwareCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))
        styleCard(llAccelerometerCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))
        styleCard(llGyroscopeCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))

        checkHardwareSensors()
        updatePermissionUI()
        updateThresholdUI(savedThreshold)
        updateDetectionControlsUI()
    }

    override fun onResume() {
        super.onResume()
        isAlertLaunched = false
        fallDetector.reset()
        updatePermissionUI()
        updateDetectionIndicators(suddenMovement = false, orientationChange = false)

        accelerometer?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        } ?: run {
            tvAccX.text = "Accelerometru indisponibil"
            tvAccY.text = "-"
            tvAccZ.text = "-"
            tvAccMagnitude.text = "Magnitudine totală: -"
        }

        gyroscope?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        } ?: run {
            tvGyroX.text = "Giroscop indisponibil"
            tvGyroY.text = "-"
            tvGyroZ.text = "-"
            tvGyroMagnitude.text = "Viteză rotație totală: -"
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        when (event?.sensor?.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val state = fallDetector.processAccelerometer(x, y, z)

                tvAccX.text = String.format(Locale.US, "Axa X: %.2f m/s²", x)
                tvAccY.text = String.format(Locale.US, "Axa Y: %.2f m/s²", y)
                tvAccZ.text = String.format(Locale.US, "Axa Z: %.2f m/s²", z)
                tvAccMagnitude.text = String.format(Locale.US, "Magnitudine totală: %.2f m/s²", state.accMagnitude)

                handleDetectionState(state)
            }

            Sensor.TYPE_GYROSCOPE -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val state = fallDetector.processGyroscope(x, y, z)

                tvGyroX.text = String.format(Locale.US, "Axa X: %.2f rad/s", x)
                tvGyroY.text = String.format(Locale.US, "Axa Y: %.2f rad/s", y)
                tvGyroZ.text = String.format(Locale.US, "Axa Z: %.2f rad/s", z)
                tvGyroMagnitude.text = String.format(Locale.US, "Viteză rotație totală: %.2f rad/s", state.gyroMagnitude)

                handleDetectionState(state)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Nu este necesara tratarea schimbarilor de precizie in aceasta etapa
    }

    private fun handleDetectionState(state: DetectionState) {
        if (!isDetectionEnabled) return

        updateDetectionIndicators(
            suddenMovement = state.suddenMovementDetected,
            orientationChange = state.orientationChangeDetected
        )

        if (state.fallDetected && !isAlertLaunched) {
            isAlertLaunched = true
            Toast.makeText(
                this,
                "Posibilă cădere detectată de senzori!",
                Toast.LENGTH_SHORT
            ).show()

            val intent = Intent(this, FallAlertActivity::class.java).apply {
                putExtra(FallAlertActivity.EXTRA_IS_SIMULATION, false)
            }
            startActivity(intent)
        }
    }

    private fun updateDetectionIndicators(suddenMovement: Boolean, orientationChange: Boolean) {
        if (suddenMovement) {
            tvSuddenMovementStatus.text = "Mișcare bruscă (acc.): DETECTATĂ!"
            tvSuddenMovementStatus.setTextColor(Color.parseColor("#C62828"))
        } else {
            tvSuddenMovementStatus.text = "Mișcare bruscă (acc.): Normal"
            tvSuddenMovementStatus.setTextColor(Color.parseColor("#334E68"))
        }

        if (orientationChange) {
            tvOrientationChangeStatus.text = "Schimbare orientare (giro.): DETECTATĂ!"
            tvOrientationChangeStatus.setTextColor(Color.parseColor("#C62828"))
        } else {
            tvOrientationChangeStatus.text = "Schimbare orientare (giro.): Normal"
            tvOrientationChangeStatus.setTextColor(Color.parseColor("#334E68"))
        }
    }

    private fun updateAccelerationThreshold(newThreshold: Float) {
        fallDetector.setAccelerationThreshold(newThreshold)
        val settingsPrefs = getSharedPreferences("SafeStepSettings", MODE_PRIVATE)
        settingsPrefs.edit().putFloat("accel_threshold", newThreshold).apply()
        updateThresholdUI(newThreshold)
        Toast.makeText(
            this,
            String.format(Locale.US, "Prag accelerație setat la %.1f m/s²", newThreshold),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateThresholdUI(currentThreshold: Float) {
        tvCurrentThreshold.text = String.format(
            Locale.US,
            "Prag accelerație: %.1f m/s² | Giroscop: %.1f rad/s",
            currentThreshold,
            fallDetector.getGyroscopeThreshold()
        )

        val activeBg = ColorStateList.valueOf(Color.parseColor("#183B5B"))
        val inactiveBg = ColorStateList.valueOf(Color.parseColor("#B0C4D4"))

        btnThresholdLow.backgroundTintList =
            if (currentThreshold == FallDetector.THRESHOLD_LOW) activeBg else inactiveBg
        btnThresholdMedium.backgroundTintList =
            if (currentThreshold == FallDetector.DEFAULT_ACCEL_THRESHOLD) activeBg else inactiveBg
        btnThresholdHigh.backgroundTintList =
            if (currentThreshold == FallDetector.THRESHOLD_HIGH) activeBg else inactiveBg

        btnThresholdLow.setTextColor(
            if (currentThreshold == FallDetector.THRESHOLD_LOW) Color.WHITE else Color.parseColor("#183B5B")
        )
        btnThresholdMedium.setTextColor(
            if (currentThreshold == FallDetector.DEFAULT_ACCEL_THRESHOLD) Color.WHITE else Color.parseColor("#183B5B")
        )
        btnThresholdHigh.setTextColor(
            if (currentThreshold == FallDetector.THRESHOLD_HIGH) Color.WHITE else Color.parseColor("#183B5B")
        )
    }

    private fun updateDetectionControlsUI() {
        if (isDetectionEnabled) {
            tvDetectionStatus.text = "Monitorizare activă"
            tvDetectionStatus.setTextColor(Color.parseColor("#2E7D32"))
            btnToggleDetection.text = "Oprește detecția"
            btnToggleDetection.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#C77700"))
        } else {
            tvDetectionStatus.text = "Monitorizare oprită"
            tvDetectionStatus.setTextColor(Color.parseColor("#C77700"))
            btnToggleDetection.text = "Pornește detecția"
            btnToggleDetection.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2E7D32"))
            updateDetectionIndicators(suddenMovement = false, orientationChange = false)
        }
    }

    private fun checkHardwareSensors() {
        val hasAccelerometer = accelerometer != null
        val hasGyroscope = gyroscope != null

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
            btnRequestPermission.setTextColor(Color.WHITE)
            btnRequestPermission.alpha = 0.7f
        } else {
            tvPermissionTitle.text = "Permisiune necesară"
            tvPermissionTitle.setTextColor(Color.parseColor("#C77700"))
            tvPermissionStatus.text = "Apasă butonul de mai jos pentru a permite accesul la senzorii de mișcare."
            styleCard(llPermissionCard, Color.parseColor("#FFF4E5"), Color.parseColor("#C77700"))
            btnRequestPermission.isEnabled = true
            btnRequestPermission.text = "Acordă permisiunea"
            btnRequestPermission.setTextColor(Color.WHITE)
            btnRequestPermission.alpha = 1.0f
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