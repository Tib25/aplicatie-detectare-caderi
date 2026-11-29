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

    // Actualizeaza starea de fiecare data cand revenim din ecranul de contacte
    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val prefs = getSharedPreferences("SafeStepContacts", MODE_PRIVATE)
        val savedContacts = prefs.getString("contacts", null)
        val responsibleName = prefs.getString("responsible_name", "") ?: ""

        val hasContacts = try {
            savedContacts != null && JSONArray(savedContacts).length() > 0
        } catch (e: Exception) {
            false
        }

        if (hasContacts) {
            val extraInfo = if (responsibleName.isNotEmpty()) {
                " Responsabil: $responsibleName."
            } else {
                ""
            }
            updateStatus(
                AppStatus.SAFE,
                "Monitorizarea este activă. Nu au fost detectate căderi.$extraInfo"
            )
        } else {
            updateStatus(AppStatus.NO_CONTACT)
        }
    }

    // Actualizeaza culorile, indicatorul si mesajul in functie de starea curenta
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

        // Stilizeaza chenarul de stare cu colturi rotunjite si margine colorata
        val cardBackground = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(16).toFloat()
            setColor(backgroundColor)
            setStroke(dpToPx(2), accentColor)
        }
        llStatusContainer.background = cardBackground

        // Stilizeaza bulina indicatorului de stare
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