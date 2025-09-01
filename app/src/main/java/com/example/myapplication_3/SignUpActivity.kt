package com.example.myapplication_3

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.myapplication_3.databinding.ActivitySignUpBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

class SignUpActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignUpBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySignUpBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()

        binding.textView.setOnClickListener {
            val intent = Intent(this, SignInActivity::class.java)
            startActivity(intent)
        }

        binding.button.setOnClickListener {
            val nome = binding.nomeEt.text.toString().trim()
            val cognome = binding.cognomeEt.text.toString().trim()
            val username = binding.usernameEt.text.toString().trim()
            val telefono = binding.telefonoEt.text.toString().trim()
            val email = binding.emailEt.text.toString().trim()
            val paese = binding.paeseEt.text.toString().trim()
            val provincia = binding.provinciaEt.text.toString().trim()
            val citta = binding.cittaEt.text.toString().trim()
            val cap = binding.capEt.text.toString().trim()
            val via = binding.viaEt.text.toString().trim()
            val password = binding.passwordEt.text.toString()
            val confermaPassword = binding.confermaPasswordEt.text.toString()

            if (nome.isNotEmpty() && cognome.isNotEmpty() && username.isNotEmpty() && telefono.isNotEmpty() &&
                email.isNotEmpty() && paese.isNotEmpty() && provincia.isNotEmpty() && citta.isNotEmpty() &&
                cap.isNotEmpty() && via.isNotEmpty() && password.isNotEmpty() && confermaPassword.isNotEmpty()) {

                if (password == confermaPassword) {
                    firebaseAuth.createUserWithEmailAndPassword(email, password).addOnCompleteListener { authTask ->
                        if (authTask.isSuccessful) {
                            val userUid = authTask.result?.user?.uid
                            if (userUid != null) {
                                val user = hashMapOf(
                                    "nome" to nome,
                                    "cognome" to cognome,
                                    "username" to username,
                                    "telefono" to telefono,
                                    "email" to email,
                                    "paese" to paese,
                                    "provincia" to provincia,
                                    "citta" to citta,
                                    "cap" to cap,
                                    "via" to via,
                                    "tokens" to 500L,
                                    "accountType" to "utente"
                                )

                                db.collection("utenti")
                                    .document(userUid)
                                    .set(user, SetOptions.merge())
                                    .addOnSuccessListener {
                                        Log.d("SignUpActivity_db", "Utente ${userUid} aggiunto correttamente a Firestore.")
                                        Toast.makeText(this, "Registrazione avvenuta con successo!", Toast.LENGTH_SHORT).show()
                                        val intent = Intent(this, SignInActivity::class.java)
                                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                                        startActivity(intent)
                                        finish()
                                    }
                                    .addOnFailureListener { e ->
                                        Log.e("SignUpActivity_db", "Errore nell'aggiunta dell'utente a Firestore per UID $userUid", e)
                                        Toast.makeText(this, "Errore nella registrazione dei dati del profilo: ${e.message}", Toast.LENGTH_LONG).show()
                                    }
                            } else {
                                Toast.makeText(this, "Errore: UID utente non disponibile dopo la registrazione.", Toast.LENGTH_SHORT).show()
                                Log.e("SignUpActivity", "UID utente nullo dopo createUserWithEmailAndPassword")
                            }
                        } else {
                            Toast.makeText(this, authTask.exception?.message ?: "Errore di registrazione sconosciuto.", Toast.LENGTH_SHORT).show()
                            Log.e("SignUpActivity", "Errore Firebase Auth: ${authTask.exception?.message}", authTask.exception)
                        }
                    }
                } else {
                    Toast.makeText(this, "Le Password non corrispondono!", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "I campi vuoti non sono ammessi!", Toast.LENGTH_SHORT).show()
            }
        }
    }
}