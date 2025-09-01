package com.example.myapplication_3

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.myapplication_3.databinding.ActivitySignInBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SignInActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignInBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        firebaseAuth = FirebaseAuth.getInstance()

        if (firebaseAuth.currentUser != null) {
            Log.d("SignIn", "onCreate: Utente già loggato, reindirizzo...")
            redirectToMain()
        } else {
            Log.d("SignIn", "onCreate: Nessun utente loggato, mostro la UI di login.")
            setupLoginUI()
        }
    }

    private fun redirectToMain() {
        val uid = firebaseAuth.currentUser!!.uid
        db.collection("canili").document(uid).get()
            .addOnSuccessListener { documentSnapshot ->
                val intent = Intent(this, MainActivity::class.java)
                if (documentSnapshot.exists()) {
                    intent.putExtra("user_type", "canile")
                } else {
                    intent.putExtra("user_type", "utente")
                }
                startActivity(intent)
                finish()
            }
            .addOnFailureListener { e ->
                Log.e("SignIn", "Errore nel recupero del tipo utente, mostro la UI di login", e)
                setupLoginUI()
            }
    }

    private fun setupLoginUI() {
        binding = ActivitySignInBinding.inflate(layoutInflater)
        setContentView(binding.root)

        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        binding.textView.setOnClickListener {
            val intent = Intent(this, SceltaSUpActivity::class.java)
            startActivity(intent)
        }

        binding.button.setOnClickListener {
            val email = binding.emailEt.text.toString()
            val pass = binding.passET.text.toString()

            if (email.isNotEmpty() && pass.isNotEmpty()) {
                firebaseAuth.signInWithEmailAndPassword(email, pass).addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        redirectToMain()
                    } else {
                        Toast.makeText(this, task.exception?.message, Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this, "I campi vuoti non sono ammessi!!", Toast.LENGTH_SHORT).show()
            }
        }

        binding.textView5.setOnClickListener {
            val intent = Intent(this, ResPassActivity::class.java)
            startActivity(intent)
        }
    }
}