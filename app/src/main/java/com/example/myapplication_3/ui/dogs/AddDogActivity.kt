package com.example.myapplication_3.ui.dogs

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.myapplication_3.R
import com.example.myapplication_3.databinding.ActivityAddDogBinding
import com.example.myapplication_3.models.Dog
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class AddDogActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddDogBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var accountType: String? = null

    private var selectedImageUri: Uri? = null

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

        accountType = intent.getStringExtra("accountType")

        binding.ivAddDogImage.setOnClickListener {
            openImageChooser()
        }

        binding.btnSaveDog.setOnClickListener {
            saveDog()
        }

        binding.etDogBirthDate.setOnClickListener {
            showDatePickerDialog()
        }
    }

    private fun showDatePickerDialog() {
        val calendar = Calendar.getInstance()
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

    private fun openImageChooser() {
        val intent = Intent(Intent.ACTION_GET_CONTENT)
        intent.type = "image/*"
        pickImageLauncher.launch(intent)
    }

    private fun saveDog() {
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
            Log.e("AddDogActivity", "Tentativo di salvare cane senza userId valido.")
            return
        }

        if (selectedImageUri != null) {
            uploadImageAndSaveDog(userId, name, breed, description, sesso, taglia, dataNascita)
        } else {
            saveDogToFirestore(userId, name, breed, description, sesso, taglia, dataNascita, "")
        }
    }

    private fun uploadImageAndSaveDog(userId: String, name: String, breed: String, description: String, sesso: String, taglia: String, dataNascita: Timestamp) {
        val fileName = UUID.randomUUID().toString() + ".jpg"
        val storagePath = "dog_images/$userId/$fileName"
        val imageRef = storage.reference.child(storagePath)

        selectedImageUri?.let { uri ->
            imageRef.putFile(uri)
                .addOnSuccessListener {
                    imageRef.downloadUrl.addOnSuccessListener { downloadUri ->
                        val imageUrl = downloadUri.toString()
                        saveDogToFirestore(userId, name, breed, description, sesso, taglia, dataNascita, imageUrl)
                    }.addOnFailureListener { e ->
                        Toast.makeText(this, "Errore nel caricamento dell'immagine.", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Errore nel caricamento dell'immagine.", Toast.LENGTH_SHORT).show()
                }
        }
    }

    private fun saveDogToFirestore(userId: String, name: String, breed: String, description: String, sesso: String, taglia: String, dataNascita: Timestamp, imageUrl: String) {
        val dogStatus = if (accountType == "canile") "di_canile" else "di_proprieta"

        val newDog = Dog(
            nome = name,
            razza = breed,
            dataNascita = dataNascita,
            descrizione = description,
            urlImmagine = imageUrl,
            sesso = sesso,
            taglia = taglia,
            dataAggiunta = Timestamp.now(),
            proprietarioId = userId,
            status = dogStatus
        )

        db.collection("cani")
            .add(newDog)
            .addOnSuccessListener { documentReference ->
                Toast.makeText(this, "Cane aggiunto con successo!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Errore nell'aggiungere il cane.", Toast.LENGTH_SHORT).show()
            }
    }
}