package com.example.falldetectionapp

import kotlin.math.sqrt
import android.os.SystemClock

data class DetectionState(
    val accMagnitude: Float,
    val gyroMagnitude: Float,
    val suddenMovementDetected: Boolean,
    val orientationChangeDetected: Boolean,
    val fallDetected: Boolean
)

class FallDetector(
    private var accelThreshold: Float = DEFAULT_ACCEL_THRESHOLD,
    private val gyroThreshold: Float = DEFAULT_GYRO_THRESHOLD
) {

    companion object {
        const val THRESHOLD_LOW = 14.0f
        const val DEFAULT_ACCEL_THRESHOLD = 18.0f
        const val THRESHOLD_HIGH = 24.0f

        const val DEFAULT_GYRO_THRESHOLD = 2.5f
        const val DETECTION_WINDOW_MS = 3000L
        const val COOLDOWN_MS = 5000L
    }

    private var lastAccMagnitude: Float = 0f
    private var lastGyroMagnitude: Float = 0f

    private var lastSuddenMovementTime: Long = 0L
    private var lastOrientationChangeTime: Long = 0L
    private var lastFallTriggeredTime: Long = 0L

    fun setAccelerationThreshold(threshold: Float) {
        accelThreshold = threshold
    }

    fun getAccelerationThreshold(): Float = accelThreshold

    fun getGyroscopeThreshold(): Float = gyroThreshold

    fun processAccelerometer(
        x: Float,
        y: Float,
        z: Float,
        currentTimeMs: Long = SystemClock.elapsedRealtime(),
        detectionEnabled: Boolean = true
    ): DetectionState {
        lastAccMagnitude = sqrt(x * x + y * y + z * z)

        //inregistram miscarile bruste doar daca detectia este activa
        if (detectionEnabled && lastAccMagnitude >= accelThreshold) {
            lastSuddenMovementTime = currentTimeMs
        }

        return evaluateState(currentTimeMs, detectionEnabled)
    }

    fun processGyroscope(
        x: Float,
        y: Float,
        z: Float,
        currentTimeMs: Long = SystemClock.elapsedRealtime(),
        detectionEnabled: Boolean = true
    ): DetectionState {
        lastGyroMagnitude = sqrt(x * x + y * y + z * z)

        //inregistram rotatiile bruste doar daca detectia este activa
        if (detectionEnabled && lastGyroMagnitude >= gyroThreshold) {
            lastOrientationChangeTime = currentTimeMs
        }

        return evaluateState(currentTimeMs, detectionEnabled)
    }

    fun reset() { //resetam evenimentele de miscare si rotatie detectate anterior
        lastSuddenMovementTime = 0L
        lastOrientationChangeTime = 0L
    }

    fun resetDetection() { //resetam complet starea detectiei la pornirea sau oprirea manuala
        reset()
        lastFallTriggeredTime = 0L
    }

    private fun evaluateState(now: Long, detectionEnabled: Boolean): DetectionState {
        //daca detectia este oprita returnam doar valorile senzorilor
        if (!detectionEnabled) {
            return DetectionState(
                accMagnitude = lastAccMagnitude,
                gyroMagnitude = lastGyroMagnitude,
                suddenMovementDetected = false,
                orientationChangeDetected = false,
                fallDetected = false
            )
        }
        val hasSuddenMovement =
            lastSuddenMovementTime > 0L && (now - lastSuddenMovementTime) <= DETECTION_WINDOW_MS
        val hasOrientationChange =
            lastOrientationChangeTime > 0L && (now - lastOrientationChangeTime) <= DETECTION_WINDOW_MS
        //permitem prima alerta imediat, apoi respectam perioada de cooldown.
        val canTrigger = lastFallTriggeredTime == 0L || (now - lastFallTriggeredTime) >= COOLDOWN_MS

        val isFall = hasSuddenMovement && hasOrientationChange && canTrigger
        if (isFall) {
            lastFallTriggeredTime = now
            lastSuddenMovementTime = 0L
            lastOrientationChangeTime = 0L
        }

        return DetectionState(
            accMagnitude = lastAccMagnitude,
            gyroMagnitude = lastGyroMagnitude,
            suddenMovementDetected = hasSuddenMovement,
            orientationChangeDetected = hasOrientationChange,
            fallDetected = isFall
        )
    }
}