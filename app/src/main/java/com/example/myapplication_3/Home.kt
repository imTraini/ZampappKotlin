package com.example.myapplication_3



import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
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
import com.example.myapplication_3.adapters.NewsAdapter
import com.example.myapplication_3.databinding.FragmentHomeBinding
import com.example.myapplication_3.models.Dog
import com.example.myapplication_3.models.News
import com.example.myapplication_3.ui.news.NewsDetailActivity
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.Query

class Home : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(requireActivity())
    }

    private lateinit var newsAdapter: NewsAdapter
    private lateinit var latestAlertAdapter: ActiveAlertsAdapter
    private val SEARCH_RADIUS_KM = 30.0
    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                getLastKnownLocationAndLoadAlerts()
            } else {
                binding.progressBar.isVisible = false
                Toast.makeText(context, "Permesso di localizzazione necessario.", Toast.LENGTH_LONG).show()
            }
        }
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupNewsRecyclerView()
        setupLatestAlertRecyclerView()
        loadNews()
        checkLocationPermissionAndLoadAlerts()
    }

    private fun setupNewsRecyclerView() {
        newsAdapter = NewsAdapter(
            onItemClick = { news ->
                val intent = Intent(requireContext(), NewsDetailActivity::class.java).apply {
                    putExtra("NEWS_TITLE", news.titolo)
                    putExtra("NEWS_DESCRIPTION", news.descrizione)
                    putExtra("NEWS_IMAGE_URL", news.urlImmagine)
                }
                startActivity(intent)
            }
        )
        binding.rvNews.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = newsAdapter
        }
    }

    private fun setupLatestAlertRecyclerView() {
        latestAlertAdapter = ActiveAlertsAdapter(isCanile = true)
        binding.rvLatestAlert.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = latestAlertAdapter
        }
    }

    private fun loadNews() {
        db.collection("news")
            .orderBy("dataCreazione", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, e ->
                if (e != null) {
                    Log.e("HomeFragment", "Errore caricamento news", e)
                    return@addSnapshotListener
                }
                val newsList = snapshots?.toObjects(News::class.java) ?: emptyList()
                newsAdapter.submitList(newsList)
            }
    }

    private fun checkLocationPermissionAndLoadAlerts() {
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED -> {
                getLastKnownLocationAndLoadAlerts()
            }
            else -> {
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun getLastKnownLocationAndLoadAlerts() {
        binding.progressBar.isVisible = true
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            if (location != null) {
                val userGeoPoint = GeoPoint(location.latitude, location.longitude)
                loadAlertsNear(userGeoPoint)
            } else {
                binding.progressBar.isVisible = false
                Toast.makeText(context, "Impossibile ottenere la posizione. Attiva il GPS.", Toast.LENGTH_LONG).show()
            }
        }
    }
    private fun loadAlertsNear(userLocation: GeoPoint) {
        db.collection("cani")
            .whereEqualTo("status", "smarrito")
            .orderBy("dataSmarrimento", Query.Direction.DESCENDING)
            .get()
            .addOnSuccessListener { documents ->
                val currentUserId = auth.currentUser?.uid
                val allLostDogs = documents.toObjects(Dog::class.java)
                val latestNearbyAlert = allLostDogs.filter { dog ->
                    (dog.proprietarioId != currentUserId) &&
                            (dog.posizioneSmarrimento != null) &&
                            isWithinRadius(userLocation, dog.posizioneSmarrimento!!, SEARCH_RADIUS_KM)
                }.take(1)
                binding.progressBar.isVisible = false
                val hasAlerts = latestNearbyAlert.isNotEmpty()
                binding.tvLatestAlertTitle.isVisible = hasAlerts
                binding.rvLatestAlert.isVisible = hasAlerts
                binding.tvNoAlerts.isVisible = !hasAlerts
                latestAlertAdapter.submitList(latestNearbyAlert)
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
        _binding = null
    }
}