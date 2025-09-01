package com.example.myapplication_3

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.myapplication_3.databinding.ActivityConfirmAdoptionBinding
import com.example.myapplication_3.models.AdoptionRequest
import com.example.myapplication_3.models.Dog
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar
import java.util.Date

class ConfirmAdoptionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConfirmAdoptionBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var dog: Dog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConfirmAdoptionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dog = intent.getParcelableExtra("EXTRA_DOG")

        if (dog == null) {
            Toast.makeText(this, "Errore: dati del cane non trovati.", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        populateUI()
        setupListeners()
    }

    private fun populateUI() {
        dog?.let {
            binding.tvDogName.text = it.nome
            binding.tvDogDescription.text = it.descrizione

            val age = getAge(it.dataNascita?.toDate())
            binding.tvDogDetails.text = "${it.razza} • ${it.taglia} • $age"

            Glide.with(this)
                .load(it.urlImmagine)
                .into(binding.ivDogImage)
        }
    }

    private fun getAge(birthDate: Date?): String {
        if (birthDate == null) return "Età non disponibile"
        val birthCal = Calendar.getInstance().apply { time = birthDate }
        val todayCal = Calendar.getInstance()

        var age = todayCal.get(Calendar.YEAR) - birthCal.get(Calendar.YEAR)
        if (todayCal.get(Calendar.DAY_OF_YEAR) < birthCal.get(Calendar.DAY_OF_YEAR)) {
            age--
        }
        return "$age anni"
    }

    private fun setupListeners() {
        binding.btnCancel.setOnClickListener {
            finish()
        }

        binding.btnSendRequest.setOnClickListener {
            sendAdoptionRequest()
        }
    }

    private fun sendAdoptionRequest() {
        val currentDog = dog ?: return
        val currentUser = auth.currentUser ?: return
        val canileId = currentDog.proprietarioId ?: return

        binding.btnSendRequest.isEnabled = false

        val newRequest = AdoptionRequest(
            richiedenteId = currentUser.uid,
            canileId = canileId,
            caneId = currentDog.id,
            dataRichiesta = Timestamp.now()
        )

        db.collection("richiesteAdozione").add(newRequest)
            .addOnSuccessListener {
                Toast.makeText(this, "Richiesta inviata con successo!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Errore durante l'invio della richiesta.", Toast.LENGTH_SHORT).show()
                binding.btnSendRequest.isEnabled = true
            }
    }
}