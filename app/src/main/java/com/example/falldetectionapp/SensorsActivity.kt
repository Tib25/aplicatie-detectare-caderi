package com.example.falldetectionapp

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SensorsActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var llDetectionCard: LinearLayout
    private lateinit var llHardwareCard: LinearLayout
    private lateinit var llAccelerometerCard: LinearLayout
    private lateinit var llGyroscopeCard: LinearLayout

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

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var gyroscope: Sensor? = null
    //verificam daca dispozitivul dispune de ambii senzori necesari detectiei
    private fun hasRequiredSensors(): Boolean {
        return accelerometer != null && gyroscope != null
    }

    private lateinit var fallDetector: FallDetector
    private var isDetectionEnabled: Boolean = true
    private var isAlertLaunched: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_sensors)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.sensorsRoot)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        llDetectionCard = findViewById(R.id.llDetectionCard)
        llHardwareCard = findViewById(R.id.llHardwareCard)
        llAccelerometerCard = findViewById(R.id.llAccelerometerCard)
        llGyroscopeCard = findViewById(R.id.llGyroscopeCard)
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

        val btnBack = findViewById<Button>(R.id.btnBackFromSensors)

        val settingsPrefs = getSharedPreferences("SafeStepSettings", MODE_PRIVATE)
        val savedThreshold = settingsPrefs.getFloat("accel_threshold", FallDetector.DEFAULT_ACCEL_THRESHOLD)
        isDetectionEnabled = settingsPrefs.getBoolean("detection_enabled", true) //incarcam ultima stare salvata a detectiei

        fallDetector = FallDetector(accelThreshold = savedThreshold)

        btnThresholdLow.setOnClickListener { updateAccelerationThreshold(FallDetector.THRESHOLD_LOW) }
        btnThresholdMedium.setOnClickListener { updateAccelerationThreshold(FallDetector.DEFAULT_ACCEL_THRESHOLD) }
        btnThresholdHigh.setOnClickListener { updateAccelerationThreshold(FallDetector.THRESHOLD_HIGH) }

        btnToggleDetection.setOnClickListener {
            isDetectionEnabled = !isDetectionEnabled
            //salvam starea detectiei in memoria locala
            settingsPrefs.edit()
                .putBoolean("detection_enabled", isDetectionEnabled)
                .apply()
            //resetam complet starea algoritmului de detectie
            fallDetector.resetDetection()
            updateDetectionControlsUI()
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
        updateThresholdUI(savedThreshold)
        updateDetectionControlsUI()

        tvAccX.text = getString(R.string.sensors_acc_x_fmt, 0f)
        tvAccY.text = getString(R.string.sensors_acc_y_fmt, 0f)
        tvAccZ.text = getString(R.string.sensors_acc_z_fmt, 0f)
        tvAccMagnitude.text = getString(R.string.sensors_acc_mag_fmt, 0f)
        tvGyroX.text = getString(R.string.sensors_gyro_x_fmt, 0f)
        tvGyroY.text = getString(R.string.sensors_gyro_y_fmt, 0f)
        tvGyroZ.text = getString(R.string.sensors_gyro_z_fmt, 0f)
        tvGyroMagnitude.text = getString(R.string.sensors_gyro_mag_fmt, 0f)
    }

    override fun onResume() {
        super.onResume()
        isAlertLaunched = false
        fallDetector.reset()
        updateDetectionIndicators(suddenMovement = false, orientationChange = false)

        accelerometer?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        } ?: run {
            tvAccX.text = getString(R.string.sensors_acc_unavail)
            tvAccY.text = "-"
            tvAccZ.text = "-"
            tvAccMagnitude.text = getString(R.string.sensors_acc_mag_unavail)
        }

        gyroscope?.let { sensor ->
            sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
        } ?: run {
            tvGyroX.text = getString(R.string.sensors_gyro_unavail)
            tvGyroY.text = "-"
            tvGyroZ.text = "-"
            tvGyroMagnitude.text = getString(R.string.sensors_gyro_mag_unavail)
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

                val state = fallDetector.processAccelerometer(x, y, z, detectionEnabled = isDetectionEnabled && hasRequiredSensors())

                tvAccX.text = getString(R.string.sensors_acc_x_fmt, x)
                tvAccY.text = getString(R.string.sensors_acc_y_fmt, y)
                tvAccZ.text = getString(R.string.sensors_acc_z_fmt, z)
                tvAccMagnitude.text = getString(R.string.sensors_acc_mag_fmt, state.accMagnitude)

                handleDetectionState(state)
            }

            Sensor.TYPE_GYROSCOPE -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]

                val state = fallDetector.processGyroscope(x, y, z, detectionEnabled = isDetectionEnabled && hasRequiredSensors())

                tvGyroX.text = getString(R.string.sensors_gyro_x_fmt, x)
                tvGyroY.text = getString(R.string.sensors_gyro_y_fmt, y)
                tvGyroZ.text = getString(R.string.sensors_gyro_z_fmt, z)
                tvGyroMagnitude.text = getString(R.string.sensors_gyro_mag_fmt, state.gyroMagnitude)

                handleDetectionState(state)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Ignoram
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
                getString(R.string.toast_fall_detected_sensors),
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
            tvSuddenMovementStatus.text = getString(R.string.sensors_sudden_detected)
            tvSuddenMovementStatus.setTextColor(Color.parseColor("#C62828"))
        } else {
            tvSuddenMovementStatus.text = getString(R.string.sensors_sudden_normal)
            tvSuddenMovementStatus.setTextColor(Color.parseColor("#334E68"))
        }

        if (orientationChange) {
            tvOrientationChangeStatus.text = getString(R.string.sensors_orient_detected)
            tvOrientationChangeStatus.setTextColor(Color.parseColor("#C62828"))
        } else {
            tvOrientationChangeStatus.text = getString(R.string.sensors_orient_normal)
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
            getString(R.string.toast_threshold_set_fmt, newThreshold),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun updateThresholdUI(currentThreshold: Float) {
        tvCurrentThreshold.text = getString(
            R.string.sensors_threshold_fmt,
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
        //dezactivam detectia daca dispozitivul nu are ambii senzori necesari.
        if (!hasRequiredSensors()) {
            tvDetectionStatus.text = getString(R.string.sensors_monitoring_unavailable)
            tvDetectionStatus.setTextColor(Color.parseColor("#C62828"))
            btnToggleDetection.isEnabled = false
            updateDetectionIndicators(
                suddenMovement = false,
                orientationChange = false
            )
            return
        }

        btnToggleDetection.isEnabled = true
        if (isDetectionEnabled) {
            tvDetectionStatus.text = getString(R.string.sensors_monitoring_active)
            tvDetectionStatus.setTextColor(Color.parseColor("#2E7D32"))
            btnToggleDetection.text = getString(R.string.btn_stop_detection)
            btnToggleDetection.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#C77700"))
        } else {
            tvDetectionStatus.text = getString(R.string.sensors_monitoring_paused)
            tvDetectionStatus.setTextColor(Color.parseColor("#C77700"))
            btnToggleDetection.text = getString(R.string.btn_start_detection)
            btnToggleDetection.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#2E7D32"))
            updateDetectionIndicators(suddenMovement = false, orientationChange = false)
        }
    }

    private fun checkHardwareSensors() {
        tvAccelerometerAvailability.text = if (accelerometer != null) {
            getString(R.string.sensors_hw_acc_avail)
        } else {
            getString(R.string.sensors_hw_acc_unavail)
        }

        tvGyroscopeAvailability.text = if (gyroscope != null) {
            getString(R.string.sensors_hw_gyro_avail)
        } else {
            getString(R.string.sensors_hw_gyro_unavail)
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