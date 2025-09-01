package com.example.myapplication_3.ui.news

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.myapplication_3.databinding.AddNewsBinding
import com.example.myapplication_3.models.News
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.UUID

class AddNewsActivity : AppCompatActivity() {

    private lateinit var binding: AddNewsBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var selectedImageUri: Uri? = null

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                selectedImageUri = uri
                Glide.with(this).load(uri).into(binding.ivNewsImage)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = AddNewsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        binding.ivNewsImage.setOnClickListener { openImageChooser() }
        binding.btnSaveNews.setOnClickListener { saveNews() }
    }

    private fun openImageChooser() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }
        pickImageLauncher.launch(intent)
    }

    private fun saveNews() {
        val title = binding.etNewsTitle.text.toString().trim()
        val description = binding.etNewsDescription.text.toString().trim()
        val authorId = auth.currentUser?.uid

        if (title.isEmpty() || description.isEmpty()) {
            Toast.makeText(this, "Titolo e descrizione sono obbligatori.", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedImageUri == null) {
            Toast.makeText(this, "Seleziona un'immagine.", Toast.LENGTH_SHORT).show()
            return
        }
        if (authorId == null) {
            Toast.makeText(this, "Errore: utente non autenticato.", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSaveNews.isEnabled = false
        uploadImageAndSaveNews(authorId, title, description)
    }

    private fun uploadImageAndSaveNews(authorId: String, title: String, description: String) {
        val fileName = UUID.randomUUID().toString()
        val imageRef = storage.reference.child("news_images/$fileName")

        selectedImageUri?.let { uri ->
            imageRef.putFile(uri)
                .addOnSuccessListener {
                    imageRef.downloadUrl.addOnSuccessListener { downloadUri ->
                        saveNewsToFirestore(authorId, title, description, downloadUri.toString())
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Errore caricamento immagine.", Toast.LENGTH_SHORT).show()
                    binding.btnSaveNews.isEnabled = true
                }
        }
    }

    private fun saveNewsToFirestore(authorId: String, title: String, description: String, imageUrl: String) {
        val newNews = News(
            titolo = title,
            descrizione = description,
            urlImmagine = imageUrl,
            autoreId = authorId
        )

        db.collection("news")
            .add(newNews)
            .addOnSuccessListener {
                Toast.makeText(this, "News pubblicata con successo!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Errore nella pubblicazione.", Toast.LENGTH_SHORT).show()
                binding.btnSaveNews.isEnabled = true
            }
    }
}