package com.example.myapplication_3.ui.profile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.myapplication_3.databinding.ActivityEditProfileBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import java.util.UUID

class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private lateinit var storageRef: StorageReference

    private lateinit var currentUserId: String
    private var selectedImageUri: Uri? = null
    private var accountType: String? = null

    companion object {
        private const val PICK_IMAGE_REQUEST = 1
        const val EXTRA_ACCOUNT_TYPE = "accountType"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()
        storageRef = storage.reference

        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Utente non autenticato. Impossibile modificare il profilo.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        currentUserId = currentUser.uid

        accountType = intent.getStringExtra(EXTRA_ACCOUNT_TYPE)

        loadUserProfile()

        binding.btnSaveProfile.setOnClickListener {
            saveUserProfile()
        }

        binding.ivProfilePic.setOnClickListener {
            openImageChooser()
        }
    }

    private fun loadUserProfile() {
        binding.progressBar.visibility = View.VISIBLE
        binding.btnSaveProfile.isEnabled = false

        val collectionName = if (accountType == "canile") "canili" else "utenti"

        db.collection(collectionName).document(currentUserId)
            .get()
            .addOnSuccessListener { document ->
                binding.progressBar.visibility = View.GONE
                binding.btnSaveProfile.isEnabled = true

                if (document.exists()) {
                    if (accountType == "canile") {
                        binding.etNome.setText(document.getString("nomeCanile"))
                        binding.etEmail.setText(document.getString("email") ?: auth.currentUser?.email)
                        // Aggiungi qui gli altri campi specifici del canile
                        binding.etTelefono.setText(document.getString("telefono"))
                        binding.etVia.setText(document.getString("via"))
                        binding.etCap.setText(document.getString("cap"))
                        binding.etCitta.setText(document.getString("citta"))
                        binding.etProvincia.setText(document.getString("provincia"))
                        binding.etPaese.setText(document.getString("paese"))

                        binding.tilCognome.visibility = View.GONE
                        binding.tilUsername.visibility = View.GONE
                    } else {
                        binding.etNome.setText(document.getString("nome"))
                        binding.etCognome.setText(document.getString("cognome"))
                        binding.etUsername.setText(document.getString("username"))
                        binding.etTelefono.setText(document.getString("telefono"))
                        binding.etEmail.setText(document.getString("email") ?: auth.currentUser?.email)
                        binding.etVia.setText(document.getString("via"))
                        binding.etCap.setText(document.getString("cap"))
                        binding.etCitta.setText(document.getString("citta"))
                        binding.etProvincia.setText(document.getString("provincia"))
                        binding.etPaese.setText(document.getString("paese"))
                    }

                    val profilePicUrl = document.getString("profilePicUrl")
                    if (!profilePicUrl.isNullOrEmpty()) {
                        Glide.with(this).load(profilePicUrl).into(binding.ivProfilePic)
                    }
                } else {
                    Toast.makeText(this, "Documento profilo non trovato. Verrà creato al primo salvataggio.", Toast.LENGTH_LONG).show()
                    binding.etEmail.setText(auth.currentUser?.email)
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                binding.btnSaveProfile.isEnabled = true
                Toast.makeText(this, "Errore nel caricamento del profilo: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e("EditProfileActivity", "Errore nel caricamento del profilo per UID $currentUserId: ${e.message}", e)
            }
    }

    private fun openImageChooser() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        startActivityForResult(intent, PICK_IMAGE_REQUEST)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.data != null) {
            selectedImageUri = data.data
            Glide.with(this).load(selectedImageUri).into(binding.ivProfilePic)
        }
    }

    private fun saveUserProfile() {
        val updatedNome = binding.etNome.text.toString().trim()
        val updatedCognome = binding.etCognome.text.toString().trim()
        val updatedUsername = binding.etUsername.text.toString().trim()
        val updatedTelefono = binding.etTelefono.text.toString().trim()
        val updatedVia = binding.etVia.text.toString().trim()
        val updatedCap = binding.etCap.text.toString().trim()
        val updatedCitta = binding.etCitta.text.toString().trim()
        val updatedProvincia = binding.etProvincia.text.toString().trim()
        val updatedPaese = binding.etPaese.text.toString().trim()
        val currentEmail = binding.etEmail.text.toString().trim()

        if (updatedNome.isEmpty() || updatedCap.isEmpty()) {
            Toast.makeText(this, "Nome e CAP sono obbligatori.", Toast.LENGTH_SHORT).show()
            return
        }
        if (updatedCap.length != 5) {
            Toast.makeText(this, "CAP non valido (deve essere di 5 cifre).", Toast.LENGTH_SHORT).show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnSaveProfile.isEnabled = false

        if (selectedImageUri != null) {
            uploadImageToFirebaseAndSaveData(updatedNome, updatedCognome, updatedUsername, updatedTelefono, currentEmail, updatedVia, updatedCap, updatedCitta, updatedProvincia, updatedPaese)
        } else {
            saveTextData(updatedNome, updatedCognome, updatedUsername, updatedTelefono, currentEmail, updatedVia, updatedCap, updatedCitta, updatedProvincia, updatedPaese, null)
        }
    }

    private fun uploadImageToFirebaseAndSaveData(nome: String, cognome: String, username: String, telefono: String, email: String, via: String, cap: String, citta: String, provincia: String, paese: String) {
        val imageRef = storageRef.child("profile_pics/${currentUserId}_${UUID.randomUUID()}")

        imageRef.putFile(selectedImageUri!!)
            .addOnSuccessListener {
                imageRef.downloadUrl.addOnSuccessListener { uri ->
                    val profilePicUrl = uri.toString()
                    saveTextData(nome, cognome, username, telefono, email, via, cap, citta, provincia, paese, profilePicUrl)
                }
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                binding.btnSaveProfile.isEnabled = true
                Toast.makeText(this, "Errore nel caricamento dell'immagine: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e("EditProfileActivity", "Errore nel caricamento dell'immagine: ${e.message}", e)
            }
    }

    private fun saveTextData(nome: String, cognome: String, username: String, telefono: String, email: String, via: String, cap: String, citta: String, provincia: String, paese: String, profilePicUrl: String?) {
        val collectionName = if (accountType == "canile") "canili" else "utenti"

        val userUpdates = if (accountType == "canile") {
            hashMapOf<String, Any>(
                "nomeCanile" to nome,
                "email" to email,
                "telefono" to telefono,
                "via" to via,
                "cap" to cap,
                "citta" to citta,
                "provincia" to provincia,
                "paese" to paese
            )
        } else {
            hashMapOf<String, Any>(
                "nome" to nome,
                "cognome" to cognome,
                "username" to username,
                "telefono" to telefono,
                "email" to email,
                "via" to via,
                "cap" to cap,
                "citta" to citta,
                "provincia" to provincia,
                "paese" to paese
            )
        }

        if (profilePicUrl != null) {
            userUpdates["profilePicUrl"] = profilePicUrl
        }

        db.collection(collectionName).document(currentUserId)
            .set(userUpdates, SetOptions.merge())
            .addOnSuccessListener {
                binding.progressBar.visibility = View.GONE
                binding.btnSaveProfile.isEnabled = true
                Toast.makeText(this, "Profilo aggiornato con successo!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                binding.progressBar.visibility = View.GONE
                binding.btnSaveProfile.isEnabled = true
                Toast.makeText(this, "Errore nell'aggiornamento del profilo: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e("EditProfileActivity", "Errore nell'aggiornamento del profilo per UID $currentUserId: ${e.message}", e)
            }
    }
}