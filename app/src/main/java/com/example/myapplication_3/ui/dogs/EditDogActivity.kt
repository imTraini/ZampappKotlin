package com.example.myapplication_3.ui.dogs

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.myapplication_3.R
import com.example.myapplication_3.databinding.ActivityAddDogBinding
import com.example.myapplication_3.models.Dog
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class EditDogActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddDogBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage

    private var selectedImageUri: Uri? = null
    private var dogId: String? = null
    private var currentImageUrl: String? = null

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedImageUri = result.data?.data
            selectedImageUri?.let {
                Glide.with(this).load(it).into(binding.ivAddDogImage)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddDogBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        binding.btnSaveDog.text = "Aggiorna Cane"
        binding.btnDeleteDog.visibility = View.VISIBLE

        dogId = intent.getStringExtra("dogId")
        if (dogId.isNullOrEmpty()) {
            Toast.makeText(this, "Errore: ID del cane non fornito per la modifica.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadDogData(dogId!!)

        binding.ivAddDogImage.setOnClickListener {
            openImageChooser()
        }

        binding.etDogBirthDate.setOnClickListener {
            showDatePickerDialog()
        }

        binding.btnSaveDog.setOnClickListener {
            updateDog()
        }

        binding.btnDeleteDog.setOnClickListener {
            showDeleteConfirmationDialog()
        }
    }

    private fun loadDogData(id: String) {
        db.collection("cani").document(id).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val dog = document.toObject(Dog::class.java)
                    dog?.let {
                        binding.etDogName.setText(it.nome)
                        binding.etDogBreed.setText(it.razza)
                        binding.etDogDescription.setText(it.descrizione)

                        it.dataNascita?.let { timestamp ->
                            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN)
                            binding.etDogBirthDate.setText(dateFormat.format(timestamp.toDate()))
                        }

                        if (it.sesso.equals("maschio", true)) {
                            binding.radioMaschio.isChecked = true
                        } else if (it.sesso.equals("femmina", true)) {
                            binding.radioFemmina.isChecked = true
                        }

                        when (it.taglia) {
                            "piccola" -> binding.radioPiccola.isChecked = true
                            "media" -> binding.radioMedia.isChecked = true
                            "grande" -> binding.radioGrande.isChecked = true
                        }

                        currentImageUrl = it.urlImmagine
                        if (!it.urlImmagine.isNullOrEmpty()) {
                            Glide.with(this).load(it.urlImmagine).into(binding.ivAddDogImage)
                        } else {
                            binding.ivAddDogImage.setImageResource(R.drawable.placeholder_dog)
                        }
                    }
                } else {
                    Toast.makeText(this, "Cane non trovato per la modifica.", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener { e ->
                Log.e("EditDogActivity", "Errore nel caricamento dei dati del cane: ${e.message}", e)
                Toast.makeText(this, "Errore nel caricamento dei dati del cane.", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    private fun openImageChooser() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        pickImageLauncher.launch(intent)
    }

    private fun showDatePickerDialog() {
        val calendar = Calendar.getInstance()
        try {
            val currentDateString = binding.etDogBirthDate.text.toString()
            if (currentDateString.isNotEmpty()) {
                val date = SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN).parse(currentDateString)
                if (date != null) {
                    calendar.time = date
                }
            }
        } catch (e: Exception) {
            // Ignora l'errore se la data non è valida, il picker si aprirà con la data odierna
        }

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(
            this,
            { _, selectedYear, selectedMonth, selectedDayOfMonth ->
                val selectedDate = Calendar.getInstance()
                selectedDate.set(selectedYear, selectedMonth, selectedDayOfMonth)

                val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN)
                val formattedDate = dateFormat.format(selectedDate.time)

                binding.etDogBirthDate.setText(formattedDate)
            },
            year,
            month,
            day
        )
        datePickerDialog.datePicker.maxDate = System.currentTimeMillis()
        datePickerDialog.show()
    }

    private fun updateDog() {
        val name = binding.etDogName.text.toString().trim()
        val breed = binding.etDogBreed.text.toString().trim()
        val description = binding.etDogDescription.text.toString().trim()

        val sesso = when (binding.radioGroupSesso.checkedRadioButtonId) {
            R.id.radio_maschio -> "maschio"
            R.id.radio_femmina -> "femmina"
            else -> ""
        }

        val taglia = when (binding.radioGroupTaglia.checkedRadioButtonId) {
            R.id.radio_piccola -> "piccola"
            R.id.radio_media -> "media"
            R.id.radio_grande -> "grande"
            else -> ""
        }

        val birthDateString = binding.etDogBirthDate.text.toString().trim()
        val dataNascita: Timestamp? = try {
            val date = SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN).parse(birthDateString)
            if (date != null) Timestamp(date) else null
        } catch (e: Exception) {
            null
        }

        if (name.isEmpty() || breed.isEmpty() || description.isEmpty() || sesso.isEmpty() || taglia.isEmpty() || dataNascita == null) {
            Toast.makeText(this, "Per favore, compila tutti i campi.", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = auth.currentUser?.uid
        if (userId.isNullOrEmpty()) {
            Toast.makeText(this, "Errore: utente non loggato o ID utente non disponibile.", Toast.LENGTH_SHORT).show()
            return
        }

        if (selectedImageUri != null) {
            uploadImageAndUpdateDog(userId, name, breed, description, sesso, taglia, dataNascita)
        } else {
            updateDogInFirestore(userId, name, breed, description, sesso, taglia, dataNascita, currentImageUrl)
        }
    }

    private fun uploadImageAndUpdateDog(userId: String, name: String, breed: String, description: String, sesso: String, taglia: String, dataNascita: Timestamp) {
        val fileName = "${UUID.randomUUID()}.jpg"
        val imageRef = storage.reference.child("dog_images/$userId/$fileName")

        selectedImageUri?.let { uri ->
            imageRef.putFile(uri)
                .addOnSuccessListener {
                    imageRef.downloadUrl.addOnSuccessListener { downloadUri ->
                        val newImageUrl = downloadUri.toString()
                        if (!currentImageUrl.isNullOrEmpty()) {
                            deleteOldImage(currentImageUrl!!)
                        }
                        updateDogInFirestore(userId, name, breed, description, sesso, taglia, dataNascita, newImageUrl)
                    }.addOnFailureListener { e ->
                        Log.e("EditDogActivity", "Errore nel recuperare l'URL della nuova immagine: ${e.message}", e)
                        Toast.makeText(this, "Errore nel caricamento della nuova immagine.", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnFailureListener { e ->
                    Log.e("EditDogActivity", "Errore nel caricamento della nuova immagine su Storage: ${e.message}", e)
                    Toast.makeText(this, "Errore nel caricamento della nuova immagine.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun deleteOldImage(imageUrl: String) {
        try {
            val oldImageRef = storage.getReferenceFromUrl(imageUrl)
            oldImageRef.delete().addOnFailureListener { e ->
                if (e is StorageException && e.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND) {
                    Log.w("EditDogActivity", "La vecchia immagine non esiste su Storage. Non è necessaria l'eliminazione.")
                } else {
                    Log.e("EditDogActivity", "Errore nell'eliminare la vecchia immagine da Storage: ${e.message}", e)
                }
            }
        } catch (e: IllegalArgumentException) {
            Log.w("EditDogActivity", "URL immagine non valido per l'eliminazione: $imageUrl", e)
        }
    }

    private fun updateDogInFirestore(userId: String, name: String, breed: String, description: String, sesso: String, taglia: String, dataNascita: Timestamp, imageUrl: String?) {
        val dogUpdates = hashMapOf<String, Any>(
            "nome" to name,
            "razza" to breed,
            "descrizione" to description,
            "dataNascita" to dataNascita,
            "sesso" to sesso,
            "taglia" to taglia,
            "urlImmagine" to (imageUrl ?: ""),
            "dataUltimaModifica" to Timestamp.now()
        )

        dogId?.let { id ->
            db.collection("cani").document(id)
                .update(dogUpdates)
                .addOnSuccessListener {
                    Toast.makeText(this, "Cane aggiornato con successo!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    Log.e("EditDogActivity", "Errore nell'aggiornare il cane su Firestore: ${e.message}", e)
                    Toast.makeText(this, "Errore nell'aggiornare il cane.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun showDeleteConfirmationDialog() {
        AlertDialog.Builder(this)
            .setTitle("Elimina Cane")
            .setMessage("Sei sicuro di voler eliminare questo cane? Verranno eliminate anche tutte le richieste di adozione associate. Questa azione è irreversibile.")
            .setPositiveButton("Sì, Elimina") { _, _ ->
                dogId?.let {
                    deleteDogAndAssociatedData(it)
                } ?: Toast.makeText(this, "Errore: ID cane non valido.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Annulla", null)
            .show()
    }

    private fun deleteDogAndAssociatedData(dogId: String) {
        val currentUserId = auth.currentUser?.uid
        if (currentUserId == null) {
            Toast.makeText(this, "Errore: utente non loggato.", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("richiesteAdozione")
            .whereEqualTo("canileId", currentUserId)
            .whereEqualTo("caneId", dogId)
            .get()
            .addOnSuccessListener { requestsSnapshot ->
                val batch = db.batch()

                for (document in requestsSnapshot.documents) {
                    batch.delete(document.reference)
                }

                val dogRef = db.collection("cani").document(dogId)
                batch.delete(dogRef)

                batch.commit()
                    .addOnSuccessListener {
                        Log.d("DeleteDog", "Cane $dogId e ${requestsSnapshot.size()} richieste eliminate da Firestore.")
                        if (!currentImageUrl.isNullOrEmpty()) {
                            deleteOldImage(currentImageUrl!!)
                        }
                        Toast.makeText(this, "Cane e richieste associate eliminati.", Toast.LENGTH_SHORT).show()
                        finish()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Errore durante l'eliminazione dei dati: ${e.message}", Toast.LENGTH_LONG).show()
                        Log.e("DeleteDog", "Errore nel commit del batch", e)
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Errore nel trovare le richieste associate: ${e.message}", Toast.LENGTH_LONG).show()
                Log.e("DeleteDog", "Errore nel get delle richieste di adozione", e)
            }
    }
}