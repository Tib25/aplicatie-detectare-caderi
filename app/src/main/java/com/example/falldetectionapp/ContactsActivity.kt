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

        val filteredContacts = contacts.filter {
            it.name.contains(search, ignoreCase = true)
        }

        if (filteredContacts.isEmpty()) {
            val emptyText = TextView(this).apply {
                text = if (search.isEmpty()) {
                    getString(R.string.contacts_empty)
                } else {
                    getString(R.string.contacts_not_found)
                }
                textSize = 16f
                gravity = Gravity.CENTER
                setPadding(16, 32, 16, 32)
            }
            llContacts.addView(emptyText)
        }

        filteredContacts.forEach { contact ->
            val contactButton = Button(this).apply {
                text = "${contact.name}\n${contact.phone}"
                textSize = 16f
                gravity = Gravity.CENTER_VERTICAL
                isAllCaps = false

                setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                        android.graphics.Color.parseColor("#DCEAF5")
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
            hint = getString(R.string.contact_name_hint)
            setSingleLine(true)
            setText(contact?.name ?: "")
        }

        val phoneInput = EditText(this).apply {
            hint = getString(R.string.contact_phone_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            filters = arrayOf(
                android.text.InputFilter.LengthFilter(10)
            )
            setSingleLine(true)
            setText(contact?.phone ?: "")
        }

        layout.addView(nameInput)
        layout.addView(phoneInput)

        val errorMessage = TextView(this).apply {
            textSize = 12f
            setTextColor(android.graphics.Color.parseColor("#D94343"))
            visibility = android.view.View.GONE
            setPadding(4, 4, 4, 8)
        }

        layout.addView(errorMessage)

        val dialog = AlertDialog.Builder(this)
            .setTitle(
                if (contact == null) R.string.contact_add_title
                else R.string.contact_edit_title
            )
            .setView(layout)
            .setPositiveButton(R.string.contact_save, null)
            .setNegativeButton(R.string.contact_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = nameInput.text.toString().trim()
                val phone = phoneInput.text.toString().trim()

                if (name.isEmpty() && phone.isEmpty()) {
                    errorMessage.text = getString(R.string.contact_error_required)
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
                    errorMessage.text = getString(R.string.contact_error_name)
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
                    errorMessage.text = getString(R.string.contact_error_phone)
                    errorMessage.visibility = android.view.View.VISIBLE

                    android.os.Handler(mainLooper).postDelayed({
                        errorMessage.visibility = android.view.View.GONE
                    }, 3000)

                    return@setOnClickListener
                }

                if (contact == null) {
                    contacts.add(
                        Contact(
                            id = UUID.randomUUID().toString(),
                            name = name,
                            phone = phone
                        )
                    )
                } else {
                    val index = contacts.indexOfFirst { it.id == contact.id }
                    if (index != -1) {
                        contacts[index] = contact.copy(
                            name = name,
                            phone = phone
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
        AlertDialog.Builder(this)
            .setTitle(contact.name)
            .setMessage(getString(R.string.contact_phone_fmt, contact.phone))
            .setPositiveButton(R.string.contact_edit) { _, _ ->
                showContactDialog(contact)
            }
            .setNegativeButton(R.string.contact_close, null)
            .setNeutralButton(R.string.contact_delete, null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(AlertDialog.BUTTON_NEUTRAL).apply {
                        setTextColor(
                            android.graphics.Color.parseColor("#D94343")
                        )

                        setOnClickListener {
                            AlertDialog.Builder(this@ContactsActivity)
                                .setTitle(R.string.contact_delete_title)
                                .setMessage(R.string.contact_delete_message)
                                .setNegativeButton(R.string.contact_cancel, null)
                                .setPositiveButton(R.string.contact_delete) { _, _ ->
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

    //functie ce salveaza contactele in memoria locala a aplicatiei
    private fun saveContacts() {
        val array = JSONArray()
        contacts.forEach { contact ->
            val obj = JSONObject()
            obj.put("id", contact.id)
            obj.put("name", contact.name)
            obj.put("phone", contact.phone)
            array.put(obj)
        }

        getSharedPreferences("SafeStepContacts", MODE_PRIVATE)
            .edit()
            .putString("contacts", array.toString())
            .remove("responsible_name")
            .remove("responsible_phone")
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
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        phone = obj.getString("phone")
                    )
                )
            }
        } catch (e: Exception) {
            contacts.clear()
        }
    }
}
