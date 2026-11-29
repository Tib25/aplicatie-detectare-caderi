package com.example.falldetectionapp

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

//definim clasa ce controleaza ecranul pentru lista cu persoanele de contact
class ContactsActivity : AppCompatActivity() {

    private lateinit var llContacts: LinearLayout //containerul in care afisam contactele
    private lateinit var etSearchContact: EditText //campul in care utilizatorul cauta persoane

    private val contacts =
        mutableListOf<Contact>() //cream o lista in care pastram toate persoanele de contact

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_contacts) //incarca interfata definita in activity_contacts

        llContacts = findViewById(R.id.llContacts)
        etSearchContact = findViewById(R.id.etSearchContact)

        loadContacts() //incarca persoanele salvate anterior
        displayContacts() //afiseaza persoanele in lista

        findViewById<Button>(R.id.btnAddContact).setOnClickListener {
            showContactDialog()
        } //identifica butonul pt adaugare de contact si deschide chenarul pentru a introduce detaliile lui

        findViewById<Button>(R.id.btnBack).setOnClickListener {
            finish()
        } //daca apasam butonul inapoi inchide ecranul de contacte si revine la pagina principala

        etSearchContact.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {
            } //adaugam un mecanism care detecteaza modificarile efectuate in bara de cautare

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                displayContacts(s.toString())
            } //apelata atunci cand utilizatorul modifica textul si actualizeaza lista pentru a afisa doar contactele care corespund cautarii

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    // functie ce se ocupa de afisarea si filtrarea persoanelor de contact
    private fun displayContacts(search: String = "") {
        llContacts.removeAllViews()

        val filteredContacts = contacts
            .filter { it.name.contains(search, ignoreCase = true) }
            .sortedByDescending { it.isResponsible } // responsabilul apare primul in lista

        if (filteredContacts.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = if (search.isEmpty()) {
                    "Nu ai încă persoane de contact."
                } else {
                    "Nu am găsit niciun contact."
                }
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(16, 32, 16, 32)
            }
            llContacts.addView(emptyText)
        }

        filteredContacts.forEach { contact ->
            val contactButton = Button(this).apply {
                text = if (contact.isResponsible) {
                    "★ ${contact.name} (Responsabil)\n${contact.phone}"
                } else {
                    "${contact.name}\n${contact.phone}"
                }
                textSize = 16f
                gravity = Gravity.CENTER_VERTICAL
                isAllCaps = false

                val bgColor = if (contact.isResponsible) "#C3E0F7" else "#DCEAF5"
                setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor(bgColor)
                    )
                )

                setTextColor(
                    android.graphics.Color.parseColor("#183B5B")
                )

                setOnClickListener {
                    showContactDetails(contact)
                }
            }

            val params = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            params.bottomMargin = 8

            llContacts.addView(contactButton, params)
        }
    }

    // functie ce gestioneaza adaugarea si editarea persoanelor de contact
    private fun showContactDialog(contact: Contact? = null) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 16, 40, 0)
        }

        val nameInput = EditText(this).apply {
            hint = "Nume și prenume"
            setSingleLine(true)
            setText(contact?.name ?: "")
        }

        val phoneInput = EditText(this).apply {
            hint = "Număr de telefon (10 cifre)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(
                android.text.InputFilter.LengthFilter(10)
            )
            setSingleLine(true)
            setText(contact?.phone ?: "")
        }

        val responsibleCheckBox = CheckBox(this).apply {
            text = "Setează ca responsabil principal"
            // Daca nu exista inca niciun responsabil, bifam automat la adaugare
            isChecked = contact?.isResponsible ?: contacts.none { it.isResponsible }
            setPadding(0, 12, 0, 8)
        }

        layout.addView(nameInput)
        layout.addView(phoneInput)
        layout.addView(responsibleCheckBox)

        val errorMessage = TextView(this).apply {
            textSize = 12f
            setTextColor(android.graphics.Color.parseColor("#D94343"))
            visibility = android.view.View.GONE
            setPadding(4, 4, 4, 8)
        }

        layout.addView(errorMessage)

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (contact == null) "Adaugă persoană" else "Editează persoana")
            .setView(layout)
            .setPositiveButton("Salvează", null)
            .setNegativeButton("Anulează", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = nameInput.text.toString().trim()
                val phone = phoneInput.text.toString().trim()

                if (name.isEmpty() && phone.isEmpty()) {
                    errorMessage.text = "Completați câmpurile obligatorii."
                    errorMessage.visibility = android.view.View.VISIBLE

                    android.os.Handler(mainLooper).postDelayed({
                        errorMessage.visibility = android.view.View.GONE
                    }, 3000)

                    return@setOnClickListener
                }

                if (name.isEmpty()) {
                    nameInput.backgroundTintList =
                        android.content.res.ColorStateList.valueOf(
                            android.graphics.Color.parseColor("#D94343")
                        )
                    errorMessage.text = "Introduceți numele persoanei."
                    errorMessage.visibility = android.view.View.VISIBLE

                    android.os.Handler(mainLooper).postDelayed({
                        errorMessage.visibility = android.view.View.GONE
                    }, 3000)

                    return@setOnClickListener
                }

                if (!phone.matches(Regex("^0[0-9]{9}$"))) {
                    phoneInput.backgroundTintList =
                        android.content.res.ColorStateList.valueOf(
                            android.graphics.Color.parseColor("#D94343")
                        )
                    errorMessage.text =
                        "Numărul trebuie să conțină 10 cifre și să înceapă cu 0."
                    errorMessage.visibility = android.view.View.VISIBLE

                    android.os.Handler(mainLooper).postDelayed({
                        errorMessage.visibility = android.view.View.GONE
                    }, 3000)

                    return@setOnClickListener
                }

                val isResponsible = responsibleCheckBox.isChecked

                // Daca aceasta persoana devine responsabil, scoatem marcajul de la ceilalti
                if (isResponsible) {
                    for (i in contacts.indices) {
                        if (contacts[i].isResponsible) {
                            contacts[i] = contacts[i].copy(isResponsible = false)
                        }
                    }
                }

                if (contact == null) {
                    contacts.add(
                        Contact(UUID.randomUUID().toString(), name, phone, isResponsible)
                    )
                } else {
                    val index = contacts.indexOfFirst { it.id == contact.id }

                    if (index != -1) {
                        contacts[index] = contact.copy(
                            name = name,
                            phone = phone,
                            isResponsible = isResponsible
                        )
                    }
                }

                saveContacts()
                displayContacts(etSearchContact.text.toString())

                dialog.dismiss()
            }
        }

        dialog.show()
    }

    // functie ce afiseaza informatiile unei persoane atunci cand utilizatorul apasa pe contactul respectiv
    private fun showContactDetails(contact: Contact) {
        val roleInfo = if (contact.isResponsible) "\nRol: Responsabil principal" else ""

        AlertDialog.Builder(this)
            .setTitle(contact.name)
            .setMessage("Număr de telefon: ${contact.phone}$roleInfo")
            .setPositiveButton("Editează") { _, _ ->
                showContactDialog(contact)
            }
            .setNegativeButton("Închide", null)
            .setNeutralButton("Șterge", null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_NEUTRAL).apply {
                        setTextColor(
                            android.graphics.Color.parseColor("#D94343")
                        )

                        setOnClickListener {
                            AlertDialog.Builder(this@ContactsActivity)
                                .setTitle("Ștergere contact")
                                .setMessage("Sigur dorești să ștergi?")
                                .setNegativeButton("Anulează", null)
                                .setPositiveButton("Șterge") { _, _ ->
                                    contacts.removeAll { it.id == contact.id }
                                    saveContacts()
                                    displayContacts(etSearchContact.text.toString())
                                }
                                .show()

                            dismiss()
                        }
                    }
                }
                show()
            }
    }

    // functie ce salveaza contactele si numarul responsabilului principal
    private fun saveContacts() {
        val array = JSONArray()

        contacts.forEach { contact ->
            val obj = JSONObject()
            obj.put("id", contact.id)
            obj.put("name", contact.name)
            obj.put("phone", contact.phone)
            obj.put("isResponsible", contact.isResponsible)
            array.put(obj)
        }

        val responsible = contacts.firstOrNull { it.isResponsible }

        getSharedPreferences("SafeStepContacts", MODE_PRIVATE)
            .edit()
            .putString("contacts", array.toString())
            .putString("responsible_name", responsible?.name ?: "")
            .putString("responsible_phone", responsible?.phone ?: "")
            .apply()
    }

    // functie ce incarca persoanele salvate anterior
    private fun loadContacts() {
        val savedData = getSharedPreferences(
            "SafeStepContacts",
            MODE_PRIVATE
        ).getString("contacts", null) ?: return

        try {
            val array = JSONArray(savedData)

            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)

                contacts.add(
                    Contact(
                        obj.getString("id"),
                        obj.getString("name"),
                        obj.getString("phone"),
                        obj.optBoolean("isResponsible", false)
                    )
                )
            }
        } catch (e: Exception) {
            contacts.clear()
        }
    }
}
