package com.example.contact_app_recycler_view

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity(), ContactAdapter.OnContactActionListener {

    private lateinit var etName: EditText
    private lateinit var etPhone: EditText
    private lateinit var btnSave: Button
    private lateinit var btnLoadContacts: Button
    private lateinit var btnSort: Button
    private lateinit var etSearch: EditText
    private lateinit var recyclerViewContacts: RecyclerView

    private val contactList = mutableListOf<Contact>()
    private lateinit var contactAdapter: ContactAdapter
    private var isAsc = true

    // Image picker for new contact or edit dialog
    private lateinit var pickImageLauncher: ActivityResultLauncher<String>
    private var currentIvProfile: ImageView? = null
    private var selectedImageUri: Uri? = null

    private val requestContactsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) loadContactsFromPhone()
            else Toast.makeText(this, "Contacts permission denied", Toast.LENGTH_SHORT).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize views
        etName = findViewById(R.id.etName)
        etPhone = findViewById(R.id.etPhone)
        btnSave = findViewById(R.id.btnSave)
        btnLoadContacts = findViewById(R.id.btnLoadContacts)
        btnSort = findViewById(R.id.btnSort)
        etSearch = findViewById(R.id.etSearch)
        recyclerViewContacts = findViewById(R.id.recyclerViewContacts)

        contactAdapter = ContactAdapter(contactList, this)
        recyclerViewContacts.layoutManager = LinearLayoutManager(this)
        recyclerViewContacts.adapter = contactAdapter

        // Search
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                contactAdapter.filter(s.toString())
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // Sort
        btnSort.setOnClickListener {
            if (isAsc) contactList.sortBy { it.name.lowercase() }
            else contactList.sortByDescending { it.name.lowercase() }
            isAsc = !isAsc
            contactAdapter.filter(etSearch.text.toString())
        }

        // Save new contact
        btnSave.setOnClickListener { saveContact() }

        // Load contacts from phone
        btnLoadContacts.setOnClickListener { checkPermissionAndLoadContacts() }

        // Image picker
        pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            uri?.let {
                selectedImageUri = it
                currentIvProfile?.setImageURI(it)
            }
        }
    }

    private fun saveContact() {
        val name = etName.text.toString().trim()
        val phone = etPhone.text.toString().trim()
        if (!validateInputs(name, phone, etName, etPhone)) return

        val contact = Contact(name, phone, selectedImageUri?.toString())
        contactList.add(contact)
        contactAdapter.filter(etSearch.text.toString())
        recyclerViewContacts.scrollToPosition(contactList.size - 1)

        etName.text.clear()
        etPhone.text.clear()
        selectedImageUri = null
        Toast.makeText(this, "Contact saved", Toast.LENGTH_SHORT).show()
    }

    private fun validateInputs(name: String, phone: String, etName: EditText, etPhone: EditText): Boolean {
        var valid = true
        if (name.isEmpty()) { etName.error = "Required"; valid = false }
        if (phone.isEmpty()) { etPhone.error = "Required"; valid = false }
        else if (phone.length < 10 || !phone.all { it.isDigit() || it == '+' }) {
            etPhone.error = "Invalid number"
            valid = false
        }
        return valid
    }

    private fun checkPermissionAndLoadContacts() {
        when {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) ==
                    PackageManager.PERMISSION_GRANTED -> loadContactsFromPhone()
            shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS) ->
                AlertDialog.Builder(this)
                    .setTitle("Permission Needed")
                    .setMessage("App needs permission to read contacts")
                    .setPositiveButton("Grant") { _, _ -> requestContactsPermission.launch(Manifest.permission.READ_CONTACTS) }
                    .setNegativeButton("Deny", null)
                    .show()
            else -> requestContactsPermission.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    private fun loadContactsFromPhone() {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection, null, null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )
        val loaded = mutableListOf<Contact>()
        cursor?.use {
            val nameIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val phoneIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (it.moveToNext()) {
                val name = it.getString(nameIdx) ?: ""
                val phone = it.getString(phoneIdx) ?: ""
                if (name.isNotBlank() && phone.isNotBlank()) loaded.add(Contact(name, phone))
            }
        }
        if (loaded.isEmpty()) Toast.makeText(this, "No contacts found", Toast.LENGTH_SHORT).show()
        else {
            contactList.clear()
            contactList.addAll(loaded)
            contactAdapter.filter("")
            Toast.makeText(this, "${loaded.size} contacts loaded", Toast.LENGTH_SHORT).show()
        }
    }

    // --- RecyclerView Callbacks ---

    override fun onItemClick(contact: Contact) {
        Toast.makeText(this, "${contact.name}\n${contact.phone}", Toast.LENGTH_SHORT).show()
    }

    override fun onEditClick(contact: Contact) {
        val position = contactList.indexOf(contact)
        if (position != -1) showEditDialog(position)
    }

    override fun onDeleteClick(contact: Contact) {
        val position = contactList.indexOf(contact)
        if (position != -1) {
            AlertDialog.Builder(this)
                .setTitle("Delete Contact")
                .setMessage("Are you sure?")
                .setPositiveButton("Yes") { _, _ ->
                    contactList.removeAt(position)
                    contactAdapter.filter(etSearch.text.toString())
                    Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("No", null)
                .show()
        }
    }

    // --- Edit Dialog ---
    private fun showEditDialog(position: Int) {
        val contact = contactList[position]
        val dialogView = LayoutInflater.from(this).inflate(R.layout.activity_dialog_edit_item, null)
        val etEditName = dialogView.findViewById<EditText>(R.id.etEditName)
        val etEditPhone = dialogView.findViewById<EditText>(R.id.etEditPhone)
        val ivProfile = dialogView.findViewById<ImageView>(R.id.ivProfile)

        etEditName.setText(contact.name)
        etEditPhone.setText(contact.phone)
        selectedImageUri = contact.photoUri?.let { Uri.parse(it) }
        if (selectedImageUri != null) ivProfile.setImageURI(selectedImageUri)
        else ivProfile.setImageResource(R.drawable.ic_person)

        ivProfile.setOnClickListener {
            currentIvProfile = ivProfile
            pickImageLauncher.launch("image/*")
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Edit Contact")
            .setView(dialogView)
            .setPositiveButton("Update", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val newName = etEditName.text.toString().trim()
            val newPhone = etEditPhone.text.toString().trim()
            if (validateInputs(newName, newPhone, etEditName, etEditPhone)) {
                contact.name = newName
                contact.phone = newPhone
                contact.photoUri = selectedImageUri?.toString()
                contactAdapter.filter(etSearch.text.toString())
                dialog.dismiss()
                Toast.makeText(this, "Contact updated", Toast.LENGTH_SHORT).show()
            }
        }
    }
}