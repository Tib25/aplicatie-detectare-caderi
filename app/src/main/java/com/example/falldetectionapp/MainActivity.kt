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
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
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
        applySavedLanguage()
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
            startActivity(Intent(this, SensorsActivity::class.java))
        }

        val btnLocation = findViewById<Button>(R.id.btnLocation)
        btnLocation.setOnClickListener {
            startActivity(Intent(this, LocationActivity::class.java))
        }

        val btnContact = findViewById<Button>(R.id.btnContact)
        btnContact.setOnClickListener {
            startActivity(Intent(this, ContactsActivity::class.java))
        }

        val btnSettings = findViewById<Button>(R.id.btnSettings)
        btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun applySavedLanguage() {
        val settingsPrefs = getSharedPreferences("SafeStepSettings", MODE_PRIVATE)
        val savedLang = settingsPrefs.getString("app_language", null)
        if (savedLang != null) {
            val currentLocales = AppCompatDelegate.getApplicationLocales()
            if (currentLocales.toLanguageTags() != savedLang) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(savedLang))
            }
        }
    }

    private fun simulateFall() {
        updateStatus(AppStatus.POSSIBLE_FALL)
        val intent = Intent(this, FallAlertActivity::class.java).apply {
            putExtra(FallAlertActivity.EXTRA_IS_SIMULATION, true)
        }
        startActivity(intent)
    }

    private fun refreshStatus() {
        // Citim informatiile despre ultima confirmare si alerta.
        val statusPrefs = getSharedPreferences("SafeStepStatus", MODE_PRIVATE)
        val lastConfirmedTime = statusPrefs.getString("last_confirmed_time", "") ?: ""
        val justConfirmed = statusPrefs.getBoolean("just_confirmed", false)
        val alertSent = statusPrefs.getBoolean("alert_sent", false)
        val lastAlertTime = statusPrefs.getString("last_alert_time", "") ?: ""

        // Citim lista contactelor salvate in memoria locala.
        val contactPrefs = getSharedPreferences("SafeStepContacts", MODE_PRIVATE)
        val savedContacts = contactPrefs.getString("contacts", null)

        val hasContacts = try { //verificam daca exista cel putin un contact salvat.
            savedContacts != null && JSONArray(savedContacts).length() > 0
        } catch (e: Exception) {
            false
        }

        if (!hasContacts) { //lipsa contactelor are prioritate la afisarea starii.
            statusPrefs.edit()
                .putBoolean("just_confirmed", false)
                .putBoolean("alert_sent", false)
                .apply()

            updateStatus(AppStatus.NO_CONTACT)
            return
        }

        if (justConfirmed) { //verificam daca utilizatorul a anulat alerta.
            statusPrefs.edit().putBoolean("just_confirmed", false).apply()

            updateStatus(
                AppStatus.SAFE,
                getString(R.string.status_alert_canceled_fmt, lastConfirmedTime)
            )
            return
        }

        if (alertSent) { //verificam daca a fost declansata o alerta.
            statusPrefs.edit().putBoolean("alert_sent", false).apply()

            updateStatus(
                AppStatus.ALERT_SENT,
                getString(R.string.status_alert_sent_time_fmt, lastAlertTime)
            )
            return
        }

        val confirmInfo = if (lastConfirmedTime.isNotEmpty()) { //pregatim informatia despre ultima confirmare.
            getString(R.string.status_last_confirm_fmt, lastConfirmedTime)
        } else {
            ""
        }

        updateStatus( //afisam starea normala a aplicatiei.
            AppStatus.SAFE,
            getString(R.string.status_safe_active) + confirmInfo
        )
    }

    fun updateStatus(status: AppStatus, customMessage: String? = null) {
        val title: String
        val message: String
        val accentColor: Int
        val backgroundColor: Int

        when (status) {
            AppStatus.SAFE -> {
                title = getString(R.string.status_safe_title)
                message = customMessage ?: getString(R.string.status_safe_default)
                accentColor = Color.parseColor("#2E7D32")
                backgroundColor = Color.parseColor("#E6F4EA")
            }
            AppStatus.NO_CONTACT -> {
                title = getString(R.string.status_no_contact_title)
                message = customMessage ?: getString(R.string.status_no_contact_msg)
                accentColor = Color.parseColor("#C77700")
                backgroundColor = Color.parseColor("#FFF4E5")
            }
            AppStatus.POSSIBLE_FALL -> {
                title = getString(R.string.status_possible_fall_title)
                message = customMessage ?: getString(R.string.status_possible_fall_msg)
                accentColor = Color.parseColor("#C62828")
                backgroundColor = Color.parseColor("#FDECEA")
            }
            AppStatus.ALERT_SENT -> {
                title = getString(R.string.status_alert_sent_title)
                message = customMessage ?: getString(R.string.status_alert_sent_default)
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