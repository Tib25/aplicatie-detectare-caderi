package com.example.falldetectionapp

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FallAlertActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_IS_SIMULATION = "extra_is_simulation"
        const val COUNTDOWN_SECONDS = 15L
    }

    private lateinit var fallAlertRoot: LinearLayout
    private lateinit var tvSimulationBadge: TextView
    private lateinit var tvAlertTitle: TextView
    private lateinit var tvAlertSubtitle: TextView
    private lateinit var llCountdownCircle: LinearLayout
    private lateinit var tvCountdown: TextView
    private lateinit var tvSecondsLabel: TextView
    private lateinit var tvAlertMessage: TextView
    private lateinit var btnImOk: Button

    private var countDownTimer: CountDownTimer? = null
    private var toneGenerator: ToneGenerator? = null
    private var isAlertActive = true
    private var isFlashHigh = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_fall_alert)

        fallAlertRoot = findViewById(R.id.fallAlertRoot)
        tvSimulationBadge = findViewById(R.id.tvSimulationBadge)
        tvAlertTitle = findViewById(R.id.tvAlertTitle)
        tvAlertSubtitle = findViewById(R.id.tvAlertSubtitle)
        llCountdownCircle = findViewById(R.id.llCountdownCircle)
        tvCountdown = findViewById(R.id.tvCountdown)
        tvSecondsLabel = findViewById(R.id.tvSecondsLabel)
        tvAlertMessage = findViewById(R.id.tvAlertMessage)
        btnImOk = findViewById(R.id.btnImOk)

        ViewCompat.setOnApplyWindowInsetsListener(fallAlertRoot) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val isSimulation = intent.getBooleanExtra(EXTRA_IS_SIMULATION, false)
        if (isSimulation) {
            tvSimulationBadge.visibility = View.VISIBLE
            tvSimulationBadge.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(12).toFloat()
                setColor(Color.parseColor("#C62828"))
            }
        }

        styleCountdownCircle(
            bgColor = Color.parseColor("#FFFFFF"),
            borderColor = Color.parseColor("#C62828")
        )

        toneGenerator = try {
            ToneGenerator(AudioManager.STREAM_ALARM, 100)
        } catch (e: Exception) {
            null
        }

        btnImOk.setOnClickListener {
            if (isAlertActive) {
                cancelAlertByUser()
            } else {
                finish()
            }
        }

        startCountdown()
    }

    private fun startCountdown() {
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(COUNTDOWN_SECONDS * 1000L, 1000L) {

            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = (millisUntilFinished + 999L) / 1000L
                tvCountdown.text = secondsLeft.toString()

                triggerVisualFlash()
                triggerAlertBeep()
                triggerShortVibration()
            }

            override fun onFinish() {
                onAlertTriggered()
            }
        }.start()
    }

    private fun triggerVisualFlash() {
        isFlashHigh = !isFlashHigh
        if (isFlashHigh) {
            fallAlertRoot.setBackgroundColor(Color.parseColor("#FFCDD2"))
            styleCountdownCircle(
                bgColor = Color.parseColor("#C62828"),
                borderColor = Color.parseColor("#8E0000")
            )
            tvCountdown.setTextColor(Color.WHITE)
            tvSecondsLabel.setTextColor(Color.parseColor("#FFEBEE"))
        } else {
            fallAlertRoot.setBackgroundColor(Color.parseColor("#FDECEA"))
            styleCountdownCircle(
                bgColor = Color.WHITE,
                borderColor = Color.parseColor("#C62828")
            )
            tvCountdown.setTextColor(Color.parseColor("#B71C1C"))
            tvSecondsLabel.setTextColor(Color.parseColor("#6D1B1B"))
        }
    }

    private fun triggerAlertBeep() {
        try {
            toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 250)
        } catch (e: Exception) {
            // Ignoram erorile audio daca dispozitivul nu are iesire audio disponibila
        }
    }

    private fun triggerShortVibration() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(250)
            }
        } catch (e: Exception) {
            // Ignoram daca emulatorul sau dispozitivul nu suporta vibratia
        }
    }

    private fun cancelAlertByUser() {
        isAlertActive = false
        stopAlertEffects()

        val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val statusPrefs = getSharedPreferences("SafeStepStatus", MODE_PRIVATE)
        statusPrefs.edit()
            .putString("last_confirmed_time", currentTime)
            .putBoolean("just_confirmed", true)
            .putBoolean("alert_sent", false)
            .apply()

        Toast.makeText(this, "Alertă anulată. Ești în siguranță!", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun onAlertTriggered() {
        isAlertActive = false
        stopAlertEffects()

        val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        val statusPrefs = getSharedPreferences("SafeStepStatus", MODE_PRIVATE)
        statusPrefs.edit()
            .putString("last_alert_time", currentTime)
            .putBoolean("alert_sent", true)
            .putBoolean("just_confirmed", false)
            .apply()

        val contactPrefs = getSharedPreferences("SafeStepContacts", MODE_PRIVATE)
        val responsibleName = contactPrefs.getString("responsible_name", "") ?: ""
        val responsiblePhone = contactPrefs.getString("responsible_phone", "") ?: ""

        fallAlertRoot.setBackgroundColor(Color.parseColor("#F9D6D5"))
        styleCountdownCircle(
            bgColor = Color.parseColor("#8E0000"),
            borderColor = Color.parseColor("#5C0000")
        )

        tvAlertTitle.text = "Alertă trimisă!"
        tvAlertTitle.setTextColor(Color.parseColor("#8E0000"))
        tvAlertSubtitle.text = "Timpul de confirmare a expirat."
        tvCountdown.text = "!"
        tvCountdown.setTextColor(Color.WHITE)
        tvSecondsLabel.text = "urgență"
        tvSecondsLabel.setTextColor(Color.parseColor("#FFCDD2"))

        tvAlertMessage.text = if (responsibleName.isNotEmpty() && responsiblePhone.isNotEmpty()) {
            "Persoana responsabilă ($responsibleName - $responsiblePhone) a fost notificată la ora $currentTime."
        } else {
            "Alerta a fost declanșată la ora $currentTime. Adaugă un contact responsabil din ecranul principal."
        }

        btnImOk.text = "Înapoi la ecranul principal"
        btnImOk.textSize = 20f
        btnImOk.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#347FA8"))
    }

    private fun stopAlertEffects() {
        countDownTimer?.cancel()
        countDownTimer = null
        try {
            toneGenerator?.stopTone()
        } catch (e: Exception) {
            // Ignoram
        }
    }

    private fun styleCountdownCircle(bgColor: Int, borderColor: Int) {
        llCountdownCircle.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(bgColor)
            setStroke(dpToPx(4), borderColor)
        }
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAlertEffects()
        toneGenerator?.release()
        toneGenerator = null
    }
}