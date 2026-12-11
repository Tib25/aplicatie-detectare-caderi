package com.example.falldetectionapp

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONArray

enum class AppStatus {
    SAFE,
    NO_CONTACT,
    POSSIBLE_FALL,
    ALERT_SENT
}

class MainActivity : AppCompatActivity() {

    private lateinit var llStatusContainer: LinearLayout
    private lateinit var viewStatusDot: View
    private lateinit var tvStatusTitle: TextView
    private lateinit var tvStatusMessage: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        llStatusContainer = findViewById(R.id.llStatusContainer)
        viewStatusDot = findViewById(R.id.viewStatusDot)
        tvStatusTitle = findViewById(R.id.tvStatusTitle)
        tvStatusMessage = findViewById(R.id.tvStatusMessage)

        val btnSimulateFall = findViewById<Button>(R.id.btnSimulateFall)
        btnSimulateFall.setOnClickListener {
            simulateFall()
        }

        val btnSensors = findViewById<Button>(R.id.btnSensors)
        btnSensors.setOnClickListener {
            val intent = Intent(this, SensorsActivity::class.java)
            startActivity(intent)
        }

        val btnLocation = findViewById<Button>(R.id.btnLocation)
        btnLocation.setOnClickListener {
            val intent = Intent(this, LocationActivity::class.java)
            startActivity(intent)
        }

        val btnContact = findViewById<Button>(R.id.btnContact)
        btnContact.setOnClickListener {
            val intent = Intent(this, ContactsActivity::class.java)
            startActivity(intent)
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun simulateFall() {
        updateStatus(AppStatus.POSSIBLE_FALL)
        val intent = Intent(this, FallAlertActivity::class.java).apply {
            putExtra(FallAlertActivity.EXTRA_IS_SIMULATION, true)
        }
        startActivity(intent)
    }

    private fun refreshStatus() {
        val statusPrefs = getSharedPreferences("SafeStepStatus", MODE_PRIVATE)
        val lastConfirmedTime = statusPrefs.getString("last_confirmed_time", "") ?: ""
        val justConfirmed = statusPrefs.getBoolean("just_confirmed", false)
        val alertSent = statusPrefs.getBoolean("alert_sent", false)
        val lastAlertTime = statusPrefs.getString("last_alert_time", "") ?: ""

        if (justConfirmed) {
            statusPrefs.edit().putBoolean("just_confirmed", false).apply()
            updateStatus(
                AppStatus.SAFE,
                "Alertă anulată. Ai confirmat că ești în siguranță la ora $lastConfirmedTime."
            )
            return
        }

        if (alertSent) {
            statusPrefs.edit().putBoolean("alert_sent", false).apply()
            updateStatus(
                AppStatus.ALERT_SENT,
                "Persoana responsabilă a fost notificată la ora $lastAlertTime."
            )
            return
        }

        val contactPrefs = getSharedPreferences("SafeStepContacts", MODE_PRIVATE)
        val savedContacts = contactPrefs.getString("contacts", null)
        val responsibleName = contactPrefs.getString("responsible_name", "") ?: ""

        val hasContacts = try {
            savedContacts != null && JSONArray(savedContacts).length() > 0
        } catch (e: Exception) {
            false
        }

        if (hasContacts) {
            val responsibleInfo = if (responsibleName.isNotEmpty()) {
                " Responsabil: $responsibleName."
            } else {
                ""
            }
            val confirmInfo = if (lastConfirmedTime.isNotEmpty()) {
                " Ultima confirmare: $lastConfirmedTime."
            } else {
                ""
            }
            updateStatus(
                AppStatus.SAFE,
                "Monitorizarea este activă.$responsibleInfo$confirmInfo"
            )
        } else {
            updateStatus(AppStatus.NO_CONTACT)
        }
    }

    fun updateStatus(status: AppStatus, customMessage: String? = null) {
        val title: String
        val message: String
        val accentColor: Int
        val backgroundColor: Int

        when (status) {
            AppStatus.SAFE -> {
                title = "Stare: În siguranță"
                message = customMessage ?: "Monitorizarea este activă. Nu au fost detectate căderi."
                accentColor = Color.parseColor("#2E7D32")
                backgroundColor = Color.parseColor("#E6F4EA")
            }
            AppStatus.NO_CONTACT -> {
                title = "Atenție: Lipsă contact"
                message = customMessage ?: "Adaugă o persoană de contact pentru a putea trimite alerte."
                accentColor = Color.parseColor("#C77700")
                backgroundColor = Color.parseColor("#FFF4E5")
            }
            AppStatus.POSSIBLE_FALL -> {
                title = "Posibilă cădere detectată!"
                message = customMessage ?: "Confirmă că ești în siguranță înainte să se trimită alerta."
                accentColor = Color.parseColor("#C62828")
                backgroundColor = Color.parseColor("#FDECEA")
            }
            AppStatus.ALERT_SENT -> {
                title = "Alertă trimisă"
                message = customMessage ?: "Persoana responsabilă a fost notificată de urgență."
                accentColor = Color.parseColor("#8E0000")
                backgroundColor = Color.parseColor("#F9D6D5")
            }
        }

        tvStatusTitle.text = title
        tvStatusTitle.setTextColor(accentColor)
        tvStatusMessage.text = message

        val cardBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(16).toFloat()
            setColor(backgroundColor)
            setStroke(dpToPx(2), accentColor)
        }
        llStatusContainer.background = cardBackground

        val dotBackground = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(accentColor)
        }
        viewStatusDot.background = dotBackground
    }

    private fun dpToPx(dp: Int): Int {
        return (dp * resources.displayMetrics.density).toInt()
    }
}