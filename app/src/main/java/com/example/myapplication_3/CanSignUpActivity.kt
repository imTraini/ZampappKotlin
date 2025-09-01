package com.example.myapplication_3

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.myapplication_3.databinding.ActivityCanSignUpBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CanSignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCanSignUpBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        binding = ActivityCanSignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        binding.textView.setOnClickListener {
            val intent = Intent(this, SignInActivity::class.java)
            startActivity(intent)
        }

        binding.button.setOnClickListener {
            val nomeCanile = binding.nomeEt.text.toString().trim()
            val telefono = binding.telefonoEt.text.toString().trim()
            val email = binding.emailEt.text.toString().trim()
            val paese = binding.paeseEt.text.toString().trim()
            val provincia = binding.provinciaEt.text.toString().trim()
            val citta = binding.cittaEt.text.toString().trim()
            val cap = binding.capEt.text.toString().trim()
            val via = binding.viaEt.text.toString().trim()
            val password = binding.passwordEt.text.toString()
            val confermaPassword = binding.confermaPasswordEt.text.toString()

            if (nomeCanile.isNotEmpty() && telefono.isNotEmpty() && email.isNotEmpty() && paese.isNotEmpty() &&
                provincia.isNotEmpty() && citta.isNotEmpty() && cap.isNotEmpty() && via.isNotEmpty() &&
                password.isNotEmpty() && confermaPassword.isNotEmpty()) {

                if (password == confermaPassword) {
                    firebaseAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener { authTask ->
                        if (authTask.isSuccessful) {
                            val currentUserUid = firebaseAuth.currentUser?.uid

                            if (currentUserUid != null) {
                                val canileData = hashMapOf(
                                    "nomeCanile" to nomeCanile,
                                    "telefono" to telefono,
                                    "email" to email,
                                    "paese" to paese,
                                    "provincia" to provincia,
                                    "citta" to citta,
                                    "cap" to cap,
                                    "via" to via,
                                    "tokens" to 0L,
                                    "accountType" to "canile"
                                )
                                db.collection("canili")
                                    .document(currentUserUid)
                                    .set(canileData)
                                    .addOnSuccessListener {
                                        Log.d("CanSignUpActivity_db", "Canile aggiunto con UID: $currentUserUid")
                                        val intent = Intent(this, MainActivity::class.java)
                                        intent.putExtra("user_type", "canile")
                                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                        startActivity(intent)
                                        finish()
                                    }
                                    .addOnFailureListener { e ->
                                        Log.w("CanSignUpActivity_db", "Errore nell'aggiunta del canile su Firestore", e)
                                        Toast.makeText(
                                            this,
                                            "Errore nella registrazione dei dati del canile: ${e.message}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        firebaseAuth.currentUser?.delete()
                                    }
                            } else {
                                Toast.makeText(this, "UID utente non disponibile dopo la registrazione.", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(this, authTask.exception?.message, Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    Toast.makeText(this, "Le password non corrispondono!", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "I campi vuoti non sono ammessi!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}