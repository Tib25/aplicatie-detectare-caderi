package com.example.falldetectionapp

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SettingsActivity : AppCompatActivity() {

    private lateinit var llLanguageCard: LinearLayout
    private lateinit var llAppInfoCard: LinearLayout
    private lateinit var tvCurrentLanguage: TextView
    private lateinit var btnSelectRo: Button
    private lateinit var btnSelectEn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_settings)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.settingsRoot)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        llLanguageCard = findViewById(R.id.llLanguageCard)
        llAppInfoCard = findViewById(R.id.llAppInfoCard)
        tvCurrentLanguage = findViewById(R.id.tvCurrentLanguage)
        btnSelectRo = findViewById(R.id.btnSelectRo)
        btnSelectEn = findViewById(R.id.btnSelectEn)
        val btnBackFromSettings = findViewById<Button>(R.id.btnBackFromSettings)

        styleCard(llLanguageCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))
        styleCard(llAppInfoCard, Color.parseColor("#FFFFFF"), Color.parseColor("#347FA8"))

        btnSelectRo.setOnClickListener {
            changeAppLanguage("ro")
        }

        btnSelectEn.setOnClickListener {
            changeAppLanguage("en")
        }

        btnBackFromSettings.setOnClickListener {
            finish()
        }

        updateLanguageUI()
    }

    private fun getActiveLanguageCode(): String {
        val currentLocales = AppCompatDelegate.getApplicationLocales()
        if (!currentLocales.isEmpty) {
            val tag = currentLocales.toLanguageTags()
            if (tag.startsWith("en")) return "en"
            if (tag.startsWith("ro")) return "ro"
        }
        val settingsPrefs = getSharedPreferences("SafeStepSettings", MODE_PRIVATE)
        return settingsPrefs.getString("app_language", "ro") ?: "ro"
    }

    private fun changeAppLanguage(languageCode: String) {
        val settingsPrefs = getSharedPreferences("SafeStepSettings", MODE_PRIVATE)
        settingsPrefs.edit().putString("app_language", languageCode).apply()

        val toastRes = if (languageCode == "en") {
            R.string.toast_lang_changed_en
        } else {
            R.string.toast_lang_changed_ro
        }
        Toast.makeText(this, getString(toastRes), Toast.LENGTH_SHORT).show()

        val appLocale = LocaleListCompat.forLanguageTags(languageCode)
        AppCompatDelegate.setApplicationLocales(appLocale)
        updateLanguageUI()
    }

    private fun updateLanguageUI() {
        val isEnglish = getActiveLanguageCode() == "en"

        tvCurrentLanguage.text = if (isEnglish) {
            getString(R.string.settings_current_language_en)
        } else {
            getString(R.string.settings_current_language_ro)
        }

        val activeBg = ColorStateList.valueOf(Color.parseColor("#183B5B"))
        val inactiveBg = ColorStateList.valueOf(Color.parseColor("#D9E6F2"))

        btnSelectRo.backgroundTintList = if (!isEnglish) activeBg else inactiveBg
        btnSelectRo.setTextColor(if (!isEnglish) Color.WHITE else Color.parseColor("#183B5B"))

        btnSelectEn.backgroundTintList = if (isEnglish) activeBg else inactiveBg
        btnSelectEn.setTextColor(if (isEnglish) Color.WHITE else Color.parseColor("#183B5B"))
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