package com.example.myapplication_3

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.myapplication_3.databinding.ActivityMainBinding
import com.example.myapplication_3.ui.adozioni.AdozioniFragment
import com.example.myapplication_3.ui.canile.CanileHome
import com.google.firebase.auth.FirebaseAuth
import androidx.appcompat.app.AppCompatDelegate

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var auth: FirebaseAuth
    private var tipoUtente: String = "utente"

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        tipoUtente = intent.getStringExtra("user_type") ?: "utente"

        setupBottomNavigation()

        replaceFragmentByUserType(R.id.home)

        binding.logoImageView.setOnClickListener {
            binding.bottomNavigationView.selectedItemId = R.id.home
        }
    }

    private fun setupBottomNavigation() {
        binding.bottomNavigationView.setOnItemSelectedListener {
            replaceFragmentByUserType(it.itemId)
            true
        }
    }

    private fun replaceFragmentByUserType(itemId: Int) {
        val fragment: Fragment = when (itemId) {
            R.id.home -> if (tipoUtente == "canile") CanileHome() else Home()
            R.id.regalo -> if (tipoUtente == "canile") DonationCanileFragment() else DonationUserFragment()
            R.id.cane -> AdozioniFragment()
            R.id.sos -> if (tipoUtente == "canile") CanileSosFragment() else SosFragment()
            R.id.profilo -> Profilo()
            else -> Home()
        }

        replaceFragment(fragment)
    }

    private fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.frame_layout, fragment)
            .commit()
    }
}
