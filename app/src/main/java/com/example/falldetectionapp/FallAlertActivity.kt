package com.example.falldetectionapp

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FallAlertActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_fall_alert)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.fallAlertRoot)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val btnImFine = findViewById<Button>(R.id.btnImFine)
        btnImFine.setOnClickListener {
            val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

            getSharedPreferences("SafeStepStatus", MODE_PRIVATE)
                .edit()
                .putString("last_confirmed_time", currentTime)
                .putBoolean("just_confirmed", true)
                .apply()

            Toast.makeText(
                this,
                "Confirmare salvată! Ești în siguranță.",
                Toast.LENGTH_SHORT
            ).show()

            finish() // inchide ecranul de alerta si revine in MainActivity
        }
    }
}