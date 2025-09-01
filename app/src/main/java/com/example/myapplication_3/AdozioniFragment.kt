package com.example.myapplication_3.ui.adozioni

import android.content.Intent
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.text.bold
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication_3.ConfirmAdoptionActivity
import com.example.myapplication_3.R
import com.example.myapplication_3.adapters.AdoptableDogsAdapter
import com.example.myapplication_3.adapters.AdoptionRequestsAdapter
import com.example.myapplication_3.databinding.FragmentAdozioniBinding
import com.example.myapplication_3.models.AdoptionRequest
import com.example.myapplication_3.models.Dog
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Calendar


class AdozioniFragment : Fragment() {

    private var _binding: FragmentAdozioniBinding? = null
    private val binding get() = _binding!!

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private lateinit var adoptableDogsAdapter: AdoptableDogsAdapter
    private lateinit var canileAdoptionRequestsAdapter: AdoptionRequestsAdapter
    private var userAdoptionRequests: List<AdoptionRequest> = emptyList()
    private var caniliList = listOf<CanileSpinnerItem>()
    private var allAdoptableDogs: List<Dog> = ArrayList()
    private var selectedCanileFilter: CanileSpinnerItem? = null
    private var selectedAgeFilter: String? = null
    private var selectedSizeFilter: String? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAdozioniBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        detectAccountTypeAndLoadData()
    }

    private fun detectAccountTypeAndLoadData() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            binding.tvEmptyList.text = "Accedi per vedere le adozioni."
            binding.tvEmptyList.visibility = View.VISIBLE
            return
        }
        binding.progressBar.visibility = View.VISIBLE

        db.collection("utenti").document(currentUser.uid).get()
            .addOnSuccessListener { utenteDoc ->
                if (utenteDoc.exists()) {
                    setupUserView(currentUser.uid)
                } else {
                    db.collection("canili").document(currentUser.uid).get()
                        .addOnSuccessListener { canileDoc ->
                            if (canileDoc.exists()) {
                                setupCanileView(currentUser.uid)
                            } else {
                                binding.progressBar.visibility = View.GONE
                                binding.tvEmptyList.text = "Account non riconosciuto."
                                binding.tvEmptyList.visibility = View.VISIBLE
                            }
                        }
                }
            }
    }
    private fun setupUserView(userId: String) {
        binding.progressBar.visibility = View.GONE
        binding.userViewContainer.visibility = View.VISIBLE
        binding.rvCanileRequests.visibility = View.GONE
        binding.tvCanileTitle.visibility = View.GONE

        binding.tvUserRequestsTitle.visibility = View.GONE
        binding.rvUserRequests.visibility = View.GONE
        binding.tvNoUserRequests.visibility = View.GONE

        adoptableDogsAdapter = AdoptableDogsAdapter { dog ->
            checkExistingRequestAndShowDialog(dog, userId)
        }
        binding.rvAdoptableDogs.apply {
            layoutManager = GridLayoutManager(context, 2)
            adapter = adoptableDogsAdapter
        }

        binding.btnFilterDogs.setOnClickListener {
            showFilterDialog()
        }

        loadCanili()
        loadUserRequests(userId)
    }

    private fun loadCanili() {
        db.collection("canili").get()
            .addOnSuccessListener { result ->
                caniliList = result.documents.mapNotNull { doc ->
                    val nome = doc.getString("nomeCanile")
                    if (nome != null) CanileSpinnerItem(doc.id, nome) else null
                }
            }
    }

    private fun showFilterDialog() {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_filter_dogs, null)

        // Rimosso il riferimento a et_filter_breed
        val canileInput = dialogView.findViewById<AutoCompleteTextView>(R.id.et_filter_canile)
        val sizeInput = dialogView.findViewById<AutoCompleteTextView>(R.id.et_filter_size)
        val ageInput = dialogView.findViewById<AutoCompleteTextView>(R.id.et_filter_age)

        val sizeOptions = resources.getStringArray(R.array.taglia_cani_options)
        val sizeAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, sizeOptions)
        sizeInput.setAdapter(sizeAdapter)

        val ageOptions = resources.getStringArray(R.array.eta_cani_options)
        val ageAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, ageOptions)
        ageInput.setAdapter(ageAdapter)

        val canileAdapter = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, caniliList)
        canileInput.setAdapter(canileAdapter)
        canileInput.setOnItemClickListener { parent, _, position, _ ->
            selectedCanileFilter = parent.adapter.getItem(position) as CanileSpinnerItem
        }

        // Popola valori esistenti (razza rimossa)
        selectedCanileFilter?.let { canileInput.setText(it.nome, false) }
        selectedSizeFilter?.let { sizeInput.setText(it, false) }
        selectedAgeFilter?.let { ageInput.setText(it, false) }

        AlertDialog.Builder(requireContext())
            .setTitle("Filtri di Ricerca")
            .setView(dialogView)
            .setPositiveButton("Applica") { _, _ ->
                selectedSizeFilter = sizeInput.text.toString().ifEmpty { null }
                selectedAgeFilter = ageInput.text.toString().ifEmpty { null }
                applyFilters()
            }
            .setNegativeButton("Annulla", null)
            .setNeutralButton("Resetta") { _, _ ->
                // Logica per la razza rimossa
                selectedSizeFilter = null
                selectedAgeFilter = null
                selectedCanileFilter = null
                applyFilters()
            }
            .show()
    }

    private fun loadUserRequests(userId: String) {
        db.collection("richiesteAdozione")
            .whereEqualTo("richiedenteId", userId)
            .addSnapshotListener { snapshots, e ->
                if (e != null) { return@addSnapshotListener }
                userAdoptionRequests = snapshots?.toObjects(AdoptionRequest::class.java) ?: emptyList()
                loadAdoptableDogs()
            }
    }

    private fun loadAdoptableDogs() {
        db.collection("cani").whereEqualTo("status", "di_canile").get()
            .addOnSuccessListener { documents ->
                allAdoptableDogs = documents.toObjects(Dog::class.java)
                applyFilters()
                adoptableDogsAdapter.setAdoptionRequests(userAdoptionRequests)
            }
    }

    private fun applyFilters() {
        val filteredDogs = allAdoptableDogs.filter { dog ->
            val sizeMatches = selectedSizeFilter.isNullOrEmpty() || isSizeMatch(dog.descrizione, selectedSizeFilter!!)
            val ageMatches = selectedAgeFilter.isNullOrEmpty() || isAgeMatch(dog.dataNascita, selectedAgeFilter!!)
            val canileMatches = selectedCanileFilter == null || dog.proprietarioId == selectedCanileFilter?.uid
            sizeMatches && ageMatches && canileMatches
        }
        adoptableDogsAdapter.setDogs(filteredDogs)
    }

    private fun isSizeMatch(description: String, sizeFilter: String): Boolean {
        val sizeKeyword = sizeFilter.split(" ")[0]
        return description.contains(sizeKeyword, ignoreCase = true)
    }

    private fun isAgeMatch(birthDate: Timestamp?, ageFilter: String): Boolean {
        if (birthDate == null) return false
        val birthCalendar = Calendar.getInstance().apply { time = birthDate.toDate() }
        val now = Calendar.getInstance()

        var months = (now.get(Calendar.YEAR) - birthCalendar.get(Calendar.YEAR)) * 12
        months += now.get(Calendar.MONTH) - birthCalendar.get(Calendar.MONTH)
        if (now.get(Calendar.DAY_OF_MONTH) < birthCalendar.get(Calendar.DAY_OF_MONTH)) {
            months--
        }
        val years = months / 12

        return when (ageFilter) {
            "Cucciolo (0-1 anno)" -> years < 1
            "Giovane (1-5 anni)" -> years in 1..4
            "Adulto (5-10 anni)" -> years in 5..9
            "Anziano (10+ anni)" -> years >= 10
            else -> false
        }
    }

    private fun checkExistingRequestAndShowDialog(dog: Dog, userId: String) {
        db.collection("richiesteAdozione")
            .whereEqualTo("richiedenteId", userId)
            .whereEqualTo("caneId", dog.id)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    val intent = Intent(requireContext(), ConfirmAdoptionActivity::class.java)
                    intent.putExtra("EXTRA_DOG", dog) // Passa l'oggetto cane
                    startActivity(intent)
                } else {
                    Toast.makeText(context, "Hai già inviato una richiesta per questo cane.", Toast.LENGTH_SHORT).show()
                }
            }
    }
    private fun setupCanileView(canileId: String) {
        binding.progressBar.visibility = View.GONE
        binding.userViewContainer.visibility = View.GONE
        binding.rvCanileRequests.visibility = View.VISIBLE
        binding.tvCanileTitle.visibility = View.VISIBLE

        canileAdoptionRequestsAdapter = AdoptionRequestsAdapter { request ->
            showCanileManagementDialog(request)
        }
        binding.rvCanileRequests.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = canileAdoptionRequestsAdapter
        }
        loadCanileRequests(canileId)
    }

    private fun loadCanileRequests(canileId: String) {
        db.collection("richiesteAdozione")
            .whereEqualTo("canileId", canileId)
            .addSnapshotListener { snapshots, e ->
                if (e != null) { return@addSnapshotListener }

                val allRequests = snapshots?.toObjects(AdoptionRequest::class.java) ?: emptyList()
                val activeRequests = allRequests.filter { it.status != "Rifiutata" }

                if (activeRequests.isEmpty()) {
                    binding.tvEmptyList.text = "Nessuna richiesta di adozione ricevuta."
                    binding.tvEmptyList.visibility = View.VISIBLE
                    binding.rvCanileRequests.visibility = View.GONE
                } else {
                    binding.tvEmptyList.visibility = View.GONE
                    binding.rvCanileRequests.visibility = View.VISIBLE
                    val sortedRequests = activeRequests.sortedByDescending { it.dataRichiesta.toDate() }
                    canileAdoptionRequestsAdapter.submitList(sortedRequests)
                }
            }
    }

    private fun showCanileManagementDialog(request: AdoptionRequest) {
        val requesterId = request.richiedenteId
        if (requesterId.isNullOrEmpty()) {
            Toast.makeText(context, "Errore: ID richiedente non trovato.", Toast.LENGTH_LONG).show()
            return
        }

        db.collection("utenti").document(requesterId).get()
            .addOnSuccessListener { doc ->
                if (!doc.exists()) {
                    Toast.makeText(context, "Errore: utente non trovato.", Toast.LENGTH_LONG).show()
                    return@addOnSuccessListener
                }

                val nome = doc.getString("nome") ?: "N/D"
                val cognome = doc.getString("cognome") ?: "N/D"
                val email = doc.getString("email") ?: "N/D"
                val telefono = doc.getString("telefono") ?: "N/D"
                val via = doc.getString("via") ?: ""
                val citta = doc.getString("citta") ?: ""
                val provincia = doc.getString("provincia") ?: ""
                val cap = doc.getString("cap") ?: ""
                val indirizzoCompleto = "$via, $citta ($provincia), $cap"

                val (nextStatus, actionText) = when (request.status) {
                    "In elaborazione" -> "Attesa moduli" to "Invia moduli idoneità"
                    "Attesa moduli" -> "Attesa controllo abitazione" to "Richiedi controllo"
                    "Attesa controllo abitazione" -> "Accettata" to "Approva adozione"
                    else -> null to null
                }

                val message = SpannableStringBuilder()
                    .bold { append("Richiedente: ") }.append("$nome $cognome\n")
                    .bold { append("Email: ") }.append("$email\n")
                    .bold { append("Telefono: ") }.append("$telefono\n")
                    .bold { append("Indirizzo: ") }.append("$indirizzoCompleto\n\n")
                    .bold { append("Stato attuale: ") }.append(request.status)

                val builder = AlertDialog.Builder(requireContext())
                    .setTitle("Dettagli Richiesta")
                    .setMessage(message)
                    .setNegativeButton("Chiudi", null)
                    .setNeutralButton("Rifiuta") { _, _ ->
                        updateRequestStatus(request.id, "Rifiutata")
                    }

                if (actionText != null) {
                    builder.setPositiveButton(actionText) { _, _ ->
                        if (nextStatus == "Accettata") {
                            finalizeAdoption(request)
                        } else {
                            updateRequestStatus(request.id, nextStatus!!)
                        }
                    }
                }
                builder.show()
            }
    }

    private fun finalizeAdoption(request: AdoptionRequest) {
        val caneId = request.caneId
        val nuovoProprietarioId = request.richiedenteId

        if (caneId.isNullOrEmpty() || nuovoProprietarioId.isNullOrEmpty()) {
            Toast.makeText(context, "Dati mancanti per completare l'adozione.", Toast.LENGTH_SHORT).show()
            return
        }

        val batch = db.batch()

        val requestRef = db.collection("richiesteAdozione").document(request.id)
        val requestUpdates = mapOf(
            "status" to "Accettata",
            "dataAggiornamentoStato" to Timestamp.now()
        )
        batch.update(requestRef, requestUpdates)

        val dogRef = db.collection("cani").document(caneId)
        val dogUpdates = mapOf(
            "status" to "di_proprieta",
            "proprietarioId" to nuovoProprietarioId
        )
        batch.update(dogRef, dogUpdates)

        batch.commit()
            .addOnSuccessListener {
                Toast.makeText(context, "Adozione approvata con successo!", Toast.LENGTH_LONG).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore nell'approvazione: ${e.message}", Toast.LENGTH_SHORT).show()
                Log.e("AdozioniFragment", "Errore nel batch di approvazione", e)
            }
    }

    private fun updateRequestStatus(requestId: String, newStatus: String) {
        val updates = mapOf(
            "status" to newStatus,
            "dataAggiornamentoStato" to Timestamp.now()
        )

        db.collection("richiesteAdozione").document(requestId)
            .update(updates)
            .addOnSuccessListener {
                Toast.makeText(context, "Stato aggiornato!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Errore durante l'aggiornamento: ${e.message}", Toast.LENGTH_SHORT).show()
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