package com.example.myapplication_3

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.example.myapplication_3.databinding.FragmentDonationUserBinding
import com.example.myapplication_3.models.Donation
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore


class DonationUserFragment : Fragment() {

    private var _binding: FragmentDonationUserBinding? = null
    private val binding get() = _binding!!

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private var caniliList = listOf<CanileSpinnerItem>()
    private var selectedCanile: CanileSpinnerItem? = null
    private var userCurrentTokens: Long = 0
    private var userFullName: String = "Donatore Anonimo"

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDonationUserBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        loadUserData()
        loadCanili()

        binding.autoCompleteCanili.setOnItemClickListener { parent, _, position, _ ->
            selectedCanile = parent.adapter.getItem(position) as CanileSpinnerItem
        }

        binding.btnDona.setOnClickListener {
            validateAndConfirmDonation()
        }
    }

    private fun loadUserData() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("utenti").document(userId).get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    userCurrentTokens = document.getLong("tokens") ?: 0
                    val nome = document.getString("nome") ?: ""
                    val cognome = document.getString("cognome") ?: ""
                    userFullName = "$nome $cognome".trim()
                    binding.tvUserTokens.text = "I tuoi token: $userCurrentTokens"
                }
            }
    }

    private fun loadCanili() {
        db.collection("canili").get()
            .addOnSuccessListener { result ->
                caniliList = result.documents.mapNotNull { doc ->
                    val nome = doc.getString("nomeCanile")
                    if (nome != null) CanileSpinnerItem(doc.id, nome) else null
                }
                val adapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, caniliList)
                binding.autoCompleteCanili.setAdapter(adapter)
            }
    }

    private fun validateAndConfirmDonation() {
        val amountString = binding.etImporto.text.toString()
        if (selectedCanile == null) {
            Toast.makeText(context, "Per favore, seleziona un canile.", Toast.LENGTH_SHORT).show()
            return
        }
        if (amountString.isBlank() || amountString.toLong() <= 0) {
            Toast.makeText(context, "Per favore, inserisci un importo valido.", Toast.LENGTH_SHORT).show()
            return
        }
        val amount = amountString.toLong()
        if (amount > userCurrentTokens) {
            Toast.makeText(context, "Non hai abbastanza token per questa donazione.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(requireContext())
            .setTitle("Conferma Donazione")
            .setMessage("Sei sicuro di voler donare $amount token a ${selectedCanile?.nome}?")
            .setPositiveButton("Conferma") { _, _ ->
                performDonation(amount)
            }
            .setNegativeButton("Annulla", null)
            .show()
    }

    private fun performDonation(amount: Long) {
        val donatoreId = auth.currentUser?.uid ?: return
        val riceventeId = selectedCanile?.uid ?: return

        binding.btnDona.isEnabled = false

        db.runTransaction { transaction ->
            val donatoreRef = db.collection("utenti").document(donatoreId)
            val riceventeRef = db.collection("canili").document(riceventeId)

            val donatoreSnapshot = transaction.get(donatoreRef)
            val riceventeSnapshot = transaction.get(riceventeRef)

            val donatoreTokens = donatoreSnapshot.getLong("tokens") ?: 0
            val riceventeTokens = riceventeSnapshot.getLong("tokens") ?: 0

            if (donatoreTokens < amount) {
                throw Exception("Saldo insufficiente.")
            }
            val nuovoSaldoDonatore = donatoreTokens - amount
            val nuovoSaldoRicevente = riceventeTokens + amount

            transaction.update(donatoreRef, "tokens", nuovoSaldoDonatore)
            transaction.update(riceventeRef, "tokens", nuovoSaldoRicevente)

            val donationId = db.collection("donazioni").document().id
            val donazioneRef = db.collection("donazioni").document(donationId)
            val newDonation = Donation(
                id = donationId,
                donatoreId = donatoreId,
                donatoreNome = userFullName,
                riceventeId = riceventeId,
                riceventeNome = selectedCanile?.nome ?: "",
                importo = amount,
                dataDonazione = Timestamp.now()
            )
            transaction.set(donazioneRef, newDonation)

            nuovoSaldoDonatore
        }.addOnSuccessListener { nuovoSaldo ->
            Toast.makeText(context, "Donazione effettuata con successo!", Toast.LENGTH_LONG).show()
            userCurrentTokens = nuovoSaldo
            binding.tvUserTokens.text = "I tuoi token: $nuovoSaldo"
            binding.etImporto.text?.clear()
            binding.btnDona.isEnabled = true
        }.addOnFailureListener { e ->
            Toast.makeText(context, "Donazione fallita: ${e.message}", Toast.LENGTH_LONG).show()
            Log.e("Donation", "Transazione fallita", e)
            binding.btnDona.isEnabled = true
        }
    }

    data class CanileSpinnerItem(val uid: String, val nome: String) {
        override fun toString(): String = nome
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}