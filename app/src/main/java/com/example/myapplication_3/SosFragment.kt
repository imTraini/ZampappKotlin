package com.example.myapplication_3

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication_3.adapters.ActiveAlertsAdapter
import com.example.myapplication_3.adapters.SosSelectionAdapter
import com.example.myapplication_3.databinding.FragmentSosBinding
import com.example.myapplication_3.models.Dog
import com.google.android.gms.location.LocationServices
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query

class SosFragment : Fragment() {

    private var _binding: FragmentSosBinding? = null
    private val binding get() = _binding!!

    private lateinit var selectionAdapter: SosSelectionAdapter
    private lateinit var alertsAdapter: ActiveAlertsAdapter
    private lateinit var nearbyAlertsAdapter: ActiveAlertsAdapter

    private var selectedDog: Dog? = null
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private var dogsListener: ListenerRegistration? = null
    private var nearbyAlertsListener: ListenerRegistration? = null

    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(requireActivity())
    }

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                sendAlertWithLocation()
            } else {
                Toast.makeText(context, "Permesso di localizzazione negato per l'invio.", Toast.LENGTH_LONG).show()
                binding.btnSendAlert.isEnabled = true
            }
        }

    private val locationPermissionForViewingLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                getLastKnownLocationAndLoadAlerts()
            } else {
                binding.progressBarNearby.isVisible = false
                Toast.makeText(context, "Permesso di localizzazione necessario per vedere gli avvisi vicini.", Toast.LENGTH_LONG).show()
            }
        }
    private val SEARCH_RADIUS_KM = 30.0

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSosBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSelectionRecyclerView()
        setupAlertsRecyclerView()
        loadUserAndDogData()
        binding.btnSendAlert.setOnClickListener {
            checkPermissionAndSendAlert()
        }

        setupNearbyAlertsRecyclerView()
        checkLocationPermissionAndLoadAlerts()
    }

    private fun checkPermissionAndSendAlert() {
        if (selectedDog == null) {
            Toast.makeText(context, "Seleziona un cane prima di inviare.", Toast.LENGTH_SHORT).show()
            return
        }
        binding.btnSendAlert.isEnabled = false
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED -> {
                sendAlertWithLocation()
            }
            else -> {
                requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun sendAlertWithLocation() {
        val dogToReport = selectedDog ?: return
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location: Location? ->
                if (location != null) {
                    val geoPoint = GeoPoint(location.latitude, location.longitude)
                    updateDogWithLocation(dogToReport, geoPoint)
                } else {
                    Toast.makeText(context, "Impossibile ottenere la posizione. Attiva il GPS.", Toast.LENGTH_LONG).show()
                    binding.btnSendAlert.isEnabled = true
                }
            }
            .addOnFailureListener {
                Toast.makeText(context, "Errore nel recupero della posizione.", Toast.LENGTH_SHORT).show()
                binding.btnSendAlert.isEnabled = true
            }
    }

    private fun updateDogWithLocation(dog: Dog, position: GeoPoint) {
        val phoneNumber = binding.etPhoneNumber.text.toString().trim()
        val dogRef = db.collection("cani").document(dog.id)
        db.runTransaction { transaction ->
            val updateMap = mutableMapOf<String, Any>(
                "status" to "smarrito",
                "dataSmarrimento" to Timestamp.now(),
                "posizioneSmarrimento" to position
            )
            if (phoneNumber.isNotEmpty()) {
                updateMap["telefonoProprietario"] = phoneNumber
            }
            transaction.update(dogRef, updateMap)
            null
        }.addOnSuccessListener {
            Toast.makeText(context, "Segnalazione per ${dog.nome} inviata!", Toast.LENGTH_SHORT).show()
            selectedDog = null
            selectionAdapter.clearSelection()
            binding.btnSendAlert.isEnabled = true
        }.addOnFailureListener { e ->
            Toast.makeText(context, "Errore nell'invio: ${e.message}", Toast.LENGTH_SHORT).show()
            binding.btnSendAlert.isEnabled = true
        }
    }

    private fun setupSelectionRecyclerView() {
        selectionAdapter = SosSelectionAdapter { dog ->
            selectedDog = dog
            Toast.makeText(requireContext(), "${dog.nome} selezionato!", Toast.LENGTH_SHORT).show()
        }
        binding.rvDogSelection.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = selectionAdapter
        }
    }

    private fun setupAlertsRecyclerView() {
        alertsAdapter = ActiveAlertsAdapter(onResolve = { dog: Dog, found: Boolean ->
            resolveAlert(dog, found)
        })
        binding.rvActiveAlerts.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = alertsAdapter
        }
    }

    private fun loadUserAndDogData() {
        val userId = auth.currentUser?.uid ?: return
        db.collection("utenti").document(userId).get().addOnSuccessListener { document ->
            if (_binding != null && document.exists()) {
                binding.etPhoneNumber.setText(document.getString("telefono") ?: "")
            }
        }

        dogsListener = db.collection("cani").whereEqualTo("proprietarioId", userId)
            .addSnapshotListener { snapshots, e ->
                if (_binding == null) return@addSnapshotListener
                if (e != null) {
                    Log.e("SosFragment", "Errore nel caricare i cani", e)
                    return@addSnapshotListener
                }

                val allUserDogs = snapshots?.toObjects(Dog::class.java) ?: emptyList()
                selectionAdapter.submitList(allUserDogs.filter { it.status == "di_proprieta" })
                val activeAlerts = allUserDogs.filter { it.status == "smarrito" }.sortedByDescending { it.dataSmarrimento }
                alertsAdapter.submitList(activeAlerts)
                binding.tvActiveAlertsTitle.text = "Le tue segnalazioni attive (${activeAlerts.size})"
                binding.tvActiveAlertsTitle.isVisible = activeAlerts.isNotEmpty()
                binding.rvActiveAlerts.isVisible = activeAlerts.isNotEmpty()
            }
    }

    private fun resolveAlert(dog: Dog, found: Boolean) {
        val dogRef = db.collection("cani").document(dog.id)
        val updates = mapOf(
            "status" to "di_proprieta",
            "dataSmarrimento" to FieldValue.delete(),
            "posizioneSmarrimento" to FieldValue.delete()
        )
        dogRef.update(updates).addOnSuccessListener {
            val message = if (found) "Ottime notizie per ${dog.nome}!" else "Segnalazione annullata."
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupNearbyAlertsRecyclerView() {
        nearbyAlertsAdapter = ActiveAlertsAdapter(isCanile = true)
        binding.rvNearbyAlerts.apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            adapter = nearbyAlertsAdapter
        }
    }

    private fun checkLocationPermissionAndLoadAlerts() {
        when {
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                getLastKnownLocationAndLoadAlerts()
            }
            else -> {
                locationPermissionForViewingLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun getLastKnownLocationAndLoadAlerts() {
        binding.progressBarNearby.isVisible = true
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                val userGeoPoint = GeoPoint(location.latitude, location.longitude)
                loadAlertsNear(userGeoPoint)
            } else {
                binding.progressBarNearby.isVisible = false
                Toast.makeText(context, "Impossibile ottenere la posizione. Attiva il GPS.", Toast.LENGTH_LONG).show()
            }
        }.addOnFailureListener {
            binding.progressBarNearby.isVisible = false
            Toast.makeText(context, "Errore nel servizio di localizzazione.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadAlertsNear(userLocation: GeoPoint) {
        nearbyAlertsListener?.remove()

        nearbyAlertsListener = db.collection("cani")
            .whereEqualTo("status", "smarrito")
            .orderBy("dataSmarrimento", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (_binding == null) return@addSnapshotListener
                if (error != null) {
                    binding.progressBarNearby.isVisible = false
                    Log.e("SosFragment", "Errore nel caricamento delle segnalazioni vicine", error)
                    return@addSnapshotListener
                }

                val allLostDogs = snapshots?.toObjects(Dog::class.java) ?: emptyList()
                val currentUserId = auth.currentUser?.uid

                val nearbyAlerts = allLostDogs.filter { dog ->
                    (dog.proprietarioId != currentUserId) &&
                            (dog.posizioneSmarrimento != null) &&
                            isWithinRadius(userLocation, dog.posizioneSmarrimento!!, SEARCH_RADIUS_KM)
                }

                binding.progressBarNearby.isVisible = false
                nearbyAlertsAdapter.submitList(nearbyAlerts)
                binding.tvNearbyAlertsTitle.text = "Segnalazioni nelle vicinanze (${nearbyAlerts.size})"
                binding.tvNearbyAlertsTitle.isVisible = true
                binding.rvNearbyAlerts.isVisible = nearbyAlerts.isNotEmpty()
            }
    }

    private fun isWithinRadius(center: GeoPoint, point: GeoPoint, radiusKm: Double): Boolean {
        val distance = FloatArray(1)
        Location.distanceBetween(
            center.latitude, center.longitude,
            point.latitude, point.longitude,
            distance
        )
        return (distance[0] / 1000) <= radiusKm
    }

    override fun onDestroyView() {
        super.onDestroyView()
        dogsListener?.remove()
        nearbyAlertsListener?.remove()
        _binding = null
    }
}